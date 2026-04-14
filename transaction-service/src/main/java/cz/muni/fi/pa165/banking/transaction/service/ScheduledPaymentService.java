package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.AuditClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ScheduledPaymentService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPaymentService.class);

    private final ScheduledPaymentRepository scheduledPaymentRepository;
    private final TransactionService transactionService;
    private final AccountClient accountClient;
    private final AuditClient auditClient;

    @Autowired
    public ScheduledPaymentService(ScheduledPaymentRepository scheduledPaymentRepository,
                                   TransactionService transactionService,
                                   AccountClient accountClient,
                                   AuditClient auditClient) {
        this.scheduledPaymentRepository = scheduledPaymentRepository;
        this.transactionService = transactionService;
        this.accountClient = accountClient;
        this.auditClient = auditClient;
    }

    public ScheduledPayment createScheduledPayment(ScheduledPayment payment) {
        // Ensure both accounts exist before persisting scheduled payment.
        accountClient.getAccount(payment.getSourceAccountId());
        accountClient.getAccount(payment.getDestinationAccountId());

        payment.setStatus(ScheduledPaymentStatus.ACTIVE);
        payment.setCreatedAt(LocalDateTime.now());
        payment.setFailureCount(0);

        if (payment.getNextExecutionDate() == null) {
            payment.setNextExecutionDate(calculateNextExecutionDate(LocalDate.now(), payment.getRecurrence()));
        } else if (payment.getNextExecutionDate().isBefore(LocalDate.now())) {
            payment.setNextExecutionDate(LocalDate.now());
        }

        ScheduledPayment saved = scheduledPaymentRepository.save(payment);

        try {
            AuditLogDto log = new AuditLogDto();
            log.setEntityType("ACCOUNT");
            log.setEntityId(saved.getSourceAccountId());
            log.setAction("CREATE_SCHEDULED_PAYMENT");
            log.setPerformedBy("system");
            log.setDetails("Created scheduled payment " + saved.getId() + " to account " + saved.getDestinationAccountId());
            auditClient.logAudit(log);
        } catch (Exception e) {
            log.warn("Failed to send CREATE_SCHEDULED_PAYMENT audit log for sourceAccountId={}", saved.getSourceAccountId(), e);
        }

        return saved;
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

                try {
                    if (!accountClient.isActive(payment.getSourceAccountId())) {
                        continue;
                    }
                    
                    transactionService.createTransfer(
                            payment.getSourceAccountId(),
                            payment.getDestinationAccountId(),
                            payment.getAmount()
                    );

                    payment.setLastExecutedAt(LocalDateTime.now());
                    payment.setNextExecutionDate(calculateNextExecutionDate(today, payment.getRecurrence()));
                    payment.setFailureCount(0);
                    scheduledPaymentRepository.save(payment);

                } catch (Exception e) {
                    payment.setFailureCount(payment.getFailureCount() + 1);
                    if (payment.getFailureCount() >= 3) {
                        payment.setStatus(ScheduledPaymentStatus.FAILED);
                        
                        try {
                            AuditLogDto log = new AuditLogDto();
                            log.setEntityType("ACCOUNT");
                            log.setEntityId(payment.getSourceAccountId());
                            log.setAction("SCHEDULED_PAYMENT_FAILED");
                            log.setPerformedBy("system");
                            log.setDetails("Scheduled payment " + payment.getId() + " failed 3 times and was deactivated.");
                            auditClient.logAudit(log);
                        } catch (Exception ex) {
                            log.warn("Failed to send SCHEDULED_PAYMENT_FAILED audit log for scheduledPaymentId={}", payment.getId(), ex);
                        }
                    }
                    scheduledPaymentRepository.save(payment);
                    log.warn("Failed to execute scheduled payment id={}", payment.getId(), e);
                }
            }
        }
    }

    private LocalDate calculateNextExecutionDate(LocalDate baseDate, Recurrence recurrence) {
        return switch (recurrence) {
            case DAILY -> baseDate.plusDays(1);
            case WEEKLY -> baseDate.plusWeeks(1);
            case MONTHLY -> baseDate.plusMonths(1);
        };
    }
}
