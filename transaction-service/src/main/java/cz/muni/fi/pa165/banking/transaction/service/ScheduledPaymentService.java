package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ScheduledPaymentService {

    private final ScheduledPaymentRepository scheduledPaymentRepository;
    private final TransactionService transactionService;
    private final AccountClient accountClient;

    @Autowired
    public ScheduledPaymentService(ScheduledPaymentRepository scheduledPaymentRepository,
                                   TransactionService transactionService,
                                   AccountClient accountClient) {
        this.scheduledPaymentRepository = scheduledPaymentRepository;
        this.transactionService = transactionService;
        this.accountClient = accountClient;
    }

    public ScheduledPayment createScheduledPayment(ScheduledPayment payment) {
        payment.setStatus(ScheduledPaymentStatus.ACTIVE);
        payment.setCreatedAt(LocalDateTime.now());
        payment.setFailureCount(0);

        if (payment.getNextExecutionDate() == null) {
            payment.setNextExecutionDate(calculateNextExecutionDate(LocalDate.now(), payment.getRecurrence()));
        } else if (payment.getNextExecutionDate().isBefore(LocalDate.now())) {
            // If user sets a past date, execute it immediately or start from future?
            // For simplicity, let's enforce immediate execution in executeDuePayments or reset it.
            // But simpler is to ensure it is at least today.
            if (payment.getNextExecutionDate().isBefore(LocalDate.now())) {
                payment.setNextExecutionDate(LocalDate.now());
            }
        }

        return scheduledPaymentRepository.save(payment);
    }

    public ScheduledPayment findById(Long id) {
        return scheduledPaymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled payment not found with id: " + id));
    }

    public List<ScheduledPayment> findByAccountId(Long accountId) {
        return scheduledPaymentRepository.findBySourceAccountId(accountId);
    }

    /**
     * Executes scheduled payments that are due today or in the past.
     * This method represents a business functionality.
     */
    @Scheduled(cron = "${app.scheduled-payments.cron:0 0 10 * * *}") // Run daily at 10 AM by default
    public void executeDuePayments() {
        LocalDate today = LocalDate.now();
        List<ScheduledPayment> payments = scheduledPaymentRepository.findAll();

        for (ScheduledPayment payment : payments) {
            if (payment.getStatus() == ScheduledPaymentStatus.ACTIVE &&
                    (payment.getNextExecutionDate().isEqual(today) || payment.getNextExecutionDate().isBefore(today))) {

                // Check if source account is active (not frozen/closed)
                // This fulfills "Payments on frozen accounts are automatically skipped"
                try {
                    if (!accountClient.isActive(payment.getSourceAccountId())) {
                        // Skip this execution, maybe log it
                        continue;
                    }

                    // Execute Transaction
                    transactionService.createTransfer(
                            payment.getSourceAccountId(),
                            payment.getDestinationAccountId(),
                            payment.getAmount()
                    );

                    // Success
                    payment.setLastExecutedAt(LocalDateTime.now());
                    payment.setNextExecutionDate(calculateNextExecutionDate(today, payment.getRecurrence()));
                    payment.setFailureCount(0);
                    scheduledPaymentRepository.save(payment);

                } catch (Exception e) {
                    // Failure logic
                    payment.setFailureCount(payment.getFailureCount() + 1);
                    if (payment.getFailureCount() >= 3) {
                        payment.setStatus(ScheduledPaymentStatus.FAILED);
                    }
                    scheduledPaymentRepository.save(payment);
                    // Log error
                    System.err.println("Failed to execute scheduled payment " + payment.getId() + ": " + e.getMessage());
                }
            }
        }
    }

    private LocalDate calculateNextExecutionDate(LocalDate baseDate, Recurrence recurrence) {
        switch (recurrence) {
            case DAILY:
                return baseDate.plusDays(1);
            case WEEKLY:
                return baseDate.plusWeeks(1);
            case MONTHLY:
                return baseDate.plusMonths(1);
            default:
                throw new IllegalArgumentException("Unknown recurrence: " + recurrence);
        }
    }
}
