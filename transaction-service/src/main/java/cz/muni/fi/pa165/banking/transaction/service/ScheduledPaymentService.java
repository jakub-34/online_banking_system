package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.metrics.TransactionMetricsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ScheduledPaymentService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPaymentService.class);

    private final ScheduledPaymentRepository scheduledPaymentRepository;
    private final TransactionService transactionService;
    private final AccountClient accountClient;
    private final AuditLogMessageProducer auditLogMessageProducer;
    private final TransactionMetricsService metrics;

    @Autowired
    public ScheduledPaymentService(ScheduledPaymentRepository scheduledPaymentRepository,
                                   TransactionService transactionService,
                                   AccountClient accountClient,
                                   AuditLogMessageProducer auditLogMessageProducer,
                                   TransactionMetricsService metrics) {
        this.scheduledPaymentRepository = scheduledPaymentRepository;
        this.transactionService = transactionService;
        this.accountClient = accountClient;
        this.auditLogMessageProducer = auditLogMessageProducer;
        this.metrics = metrics;
    }

    @Transactional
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

        AuditLogDto auditLog = new AuditLogDto();
        auditLog.setEntityType("ACCOUNT");
        auditLog.setEntityId(saved.getSourceAccountId());
        auditLog.setAction("CREATE_SCHEDULED_PAYMENT");
        auditLog.setPerformedBy("system");
        auditLog.setDetails("Created scheduled payment " + saved.getId() + " to account " + saved.getDestinationAccountId());
        auditLogMessageProducer.sendAuditLog(auditLog);

        metrics.scheduledPaymentCreated();
        return saved;
    }

    @Transactional(readOnly = true)
    public ScheduledPayment findById(Long id) {
        return scheduledPaymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled payment not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<ScheduledPayment> findByAccountId(Long accountId) {
        return scheduledPaymentRepository.findBySourceAccountIdOrderByNextExecutionDateAsc(accountId);
    }

    /**
     * Executes scheduled payments that are due today or in the past.
     * This method represents a business functionality.
     */
    @Transactional
    @Scheduled(cron = "${app.scheduled-payments.cron:0 0 10 * * *}") // Run daily at 10 AM by default
    public void executeDuePayments() {
        LocalDate today = LocalDate.now();
        List<ScheduledPayment> payments = scheduledPaymentRepository.findByStatusAndNextExecutionDateLessThanEqual(
                ScheduledPaymentStatus.ACTIVE, today);

        for (ScheduledPayment payment : payments) {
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
                metrics.scheduledPaymentExecuted();

            } catch (Exception e) {
                payment.setFailureCount(payment.getFailureCount() + 1);
                if (payment.getFailureCount() >= 3) {
                    payment.setStatus(ScheduledPaymentStatus.FAILED);

                    AuditLogDto auditLog = new AuditLogDto();
                    auditLog.setEntityType("ACCOUNT");
                    auditLog.setEntityId(payment.getSourceAccountId());
                    auditLog.setAction("SCHEDULED_PAYMENT_FAILED");
                    auditLog.setPerformedBy("system");
                    auditLog.setDetails("Scheduled payment " + payment.getId() + " failed 3 times and was deactivated.");
                    auditLogMessageProducer.sendAuditLog(auditLog);
                }
                scheduledPaymentRepository.save(payment);
                metrics.scheduledPaymentFailed();
                log.warn("Failed to execute scheduled payment id={}", payment.getId(), e);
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
