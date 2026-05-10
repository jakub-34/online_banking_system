package cz.muni.fi.pa165.banking.audit.admin;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminDataService {

    private final AuditLogRepository auditLogRepository;
    private final AlertRepository alertRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminDataService(AuditLogRepository auditLogRepository, AlertRepository alertRepository) {
        this.auditLogRepository = auditLogRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional
    public void clear() {
        alertRepository.deleteAllInBatch();
        auditLogRepository.deleteAllInBatch();
        entityManager.createNativeQuery("ALTER TABLE audit_logs ALTER COLUMN id RESTART WITH 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE alerts ALTER COLUMN id RESTART WITH 1").executeUpdate();
    }

    @Transactional
    public void reseed() {
        clear();

        auditLogRepository.saveAll(List.of(
                auditLog(EntityType.CUSTOMER, 501L, "CUSTOMER_CREATED", "account-service",
                        LocalDateTime.of(2026, 5, 1, 9, 10),
                        "Customer Eva Novakova registered with preferred currency CZK"),
                auditLog(EntityType.ACCOUNT, 1001L, "ACCOUNT_CREATED", "account-service",
                        LocalDateTime.of(2026, 5, 1, 9, 12),
                        "Current account created for customer 501 in CZK"),
                auditLog(EntityType.ACCOUNT, 1001L, "ACCOUNT_CREDITED", "account-service",
                        LocalDateTime.of(2026, 5, 2, 14, 20),
                        "Initial salary deposit of 42000.00 CZK"),
                auditLog(EntityType.TRANSACTION, 3001L, "DEPOSIT", "transaction-service",
                        LocalDateTime.of(2026, 5, 2, 14, 21),
                        transactionDetails("42000.00", "CZK", 0L, 1001L)),
                auditLog(EntityType.CURRENCY, 203L, "EXCHANGE_RATE_CREATED", "currency-service",
                        LocalDateTime.of(2026, 5, 3, 8, 30),
                        "Exchange rate CZK to EUR saved with rate 0.040"),
                auditLog(EntityType.TRANSACTION, 3002L, "TRANSFER", "transaction-service",
                        LocalDateTime.of(2026, 5, 4, 11, 5),
                        transactionDetails("1250.00", "CZK", 1001L, 2001L)),
                auditLog(EntityType.TRANSACTION, 3003L, "TRANSFER", "transaction-service",
                        LocalDateTime.of(2026, 5, 5, 2, 15),
                        transactionDetails("300.00", "EUR", 2001L, 1001L)),
                auditLog(EntityType.ACCOUNT, 1001L, "ACCOUNT_DEBITED", "account-service",
                        LocalDateTime.of(2026, 5, 6, 18, 15, 5),
                        "ATM withdrawal of 1000.00 CZK"),
                auditLog(EntityType.ACCOUNT, 1001L, "ACCOUNT_DEBITED", "account-service",
                        LocalDateTime.of(2026, 5, 6, 18, 15, 20),
                        "Card payment at grocery store for 845.50 CZK"),
                auditLog(EntityType.ACCOUNT, 1001L, "ACCOUNT_DEBITED", "account-service",
                        LocalDateTime.of(2026, 5, 6, 18, 15, 35),
                        "Online payment for utilities for 2190.00 CZK")
        ));

        alertRepository.saveAll(List.of(
                alert(1001L, "HIGH_VELOCITY_ACTIVITY", AlertSeverity.HIGH, AlertStatus.OPEN,
                        LocalDateTime.of(2026, 5, 6, 18, 15, 36),
                        "Three debit operations were detected on account 1001 within one minute."),
                alert(2001L, "NIGHT_TIME_ACTIVITY", AlertSeverity.LOW, AlertStatus.RESOLVED,
                        LocalDateTime.of(2026, 5, 5, 2, 16),
                        "Transaction activity was detected during night hours for account 2001.")
        ));
    }

    private static AuditLog auditLog(EntityType entityType, Long entityId, String action, String performedBy,
                                     LocalDateTime timestamp, String details) {
        AuditLog auditLog = new AuditLog();
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setAction(action);
        auditLog.setPerformedBy(performedBy);
        auditLog.setTimestamp(timestamp);
        auditLog.setDetails(details);
        return auditLog;
    }

    private static Alert alert(Long accountId, String ruleType, AlertSeverity severity, AlertStatus status,
                               LocalDateTime createdAt, String description) {
        Alert alert = new Alert();
        alert.setAccountId(accountId);
        alert.setRuleType(ruleType);
        alert.setSeverity(severity);
        alert.setStatus(status);
        alert.setCreatedAt(createdAt);
        alert.setDescription(description);
        return alert;
    }

    private static String transactionDetails(String amount, String currency,
                                             long sourceAccountId, long destinationAccountId) {
        return """
                {"amount":%s,"currency":"%s","sourceAccountId":%d,"destinationAccountId":%d}
                """.formatted(amount, currency, sourceAccountId, destinationAccountId);
    }
}
