package cz.muni.fi.pa165.banking.audit.util;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.api.*;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;

import java.time.LocalDateTime;

public class TestDataFactory {

    public static final Long ALERT_ID = 1L;
    public static final Long AUDIT_LOG_ID = 1L;
    public static final Long ACCOUNT_ID = 10L;
    public static final Long ENTITY_ID = 10L;
    public static final String ENTITY_TYPE_ACCOUNT = "ACCOUNT";
    public static final String ENTITY_TYPE_TRANSACTION = "TRANSACTION";
    public static final String ACTION = "CREATE";
    public static final String PERFORMED_BY = "admin";
    public static final LocalDateTime TIMESTAMP = LocalDateTime.of(2026, 1, 1, 10, 0);

    // --- Entities ---

    public static Alert alertEntity() {
        Alert alert = new Alert();
        alert.setId(ALERT_ID);
        alert.setRuleType("NIGHT_TIME_ACTIVITY");
        alert.setSeverity(AlertSeverity.LOW);
        alert.setAccountId(ACCOUNT_ID);
        alert.setStatus(AlertStatus.OPEN);
        alert.setCreatedAt(TIMESTAMP);
        alert.setDescription("Suspicious activity detected during night hours for entity ID: " + ACCOUNT_ID);
        return alert;
    }

    public static Alert resolvedAlertEntity() {
        Alert alert = alertEntity();
        alert.setStatus(AlertStatus.RESOLVED);
        return alert;
    }

    public static Alert highSeverityAlertEntity() {
        Alert alert = new Alert();
        alert.setId(2L);
        alert.setRuleType("HIGH_VELOCITY_ACTIVITY");
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setAccountId(ACCOUNT_ID);
        alert.setStatus(AlertStatus.OPEN);
        alert.setCreatedAt(TIMESTAMP);
        alert.setDescription("High frequency of actions detected for entity ID: " + ACCOUNT_ID);
        return alert;
    }

    public static AuditLog auditLogEntity() {
        AuditLog log = new AuditLog();
        log.setId(AUDIT_LOG_ID);
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(ENTITY_ID);
        log.setAction(ACTION);
        log.setPerformedBy(PERFORMED_BY);
        log.setTimestamp(TIMESTAMP);
        return log;
    }

    public static AuditLog transactionAuditLogEntity() {
        AuditLog log = new AuditLog();
        log.setId(2L);
        log.setEntityType(EntityType.TRANSACTION);
        log.setEntityId(ENTITY_ID);
        log.setAction("TRANSFER");
        log.setPerformedBy(PERFORMED_BY);
        log.setTimestamp(TIMESTAMP);
        log.setDetails("{\"amount\":\"500.00\",\"currency\":\"CZK\",\"sourceAccountId\":10,\"destinationAccountId\":20}");
        return log;
    }

    // --- DTOs ---

    public static AuditLogCreateDto auditLogCreateDto() {
        AuditLogCreateDto dto = new AuditLogCreateDto();
        dto.setEntityType(ENTITY_TYPE_ACCOUNT);
        dto.setEntityId(ENTITY_ID);
        dto.setAction(ACTION);
        dto.setPerformedBy(PERFORMED_BY);
        return dto;
    }

    public static AuditLogBasicViewDto auditLogBasicViewDto() {
        AuditLogBasicViewDto dto = new AuditLogBasicViewDto();
        dto.setId(AUDIT_LOG_ID);
        dto.setEntityType(ENTITY_TYPE_ACCOUNT);
        dto.setEntityId(ENTITY_ID);
        dto.setAction(ACTION);
        dto.setTimestamp(TIMESTAMP);
        return dto;
    }

    public static AuditLogDetailedViewDto auditLogDetailedViewDto() {
        AuditLogDetailedViewDto dto = new AuditLogDetailedViewDto();
        dto.setId(AUDIT_LOG_ID);
        dto.setEntityType(ENTITY_TYPE_ACCOUNT);
        dto.setEntityId(ENTITY_ID);
        dto.setAction(ACTION);
        dto.setPerformedBy(PERFORMED_BY);
        dto.setTimestamp(TIMESTAMP);
        return dto;
    }

    public static AlertBasicViewDto alertBasicViewDto() {
        AlertBasicViewDto dto = new AlertBasicViewDto();
        dto.setId(ALERT_ID);
        dto.setSeverity(AlertSeverity.LOW);
        dto.setStatus(AlertStatus.OPEN);
        dto.setCreatedAt(TIMESTAMP);
        return dto;
    }

    public static AlertDetailedViewDto alertDetailedViewDto() {
        AlertDetailedViewDto dto = new AlertDetailedViewDto();
        dto.setId(ALERT_ID);
        dto.setRuleType("NIGHT_TIME_ACTIVITY");
        dto.setSeverity(AlertSeverity.LOW);
        dto.setAccountId(ACCOUNT_ID);
        dto.setStatus(AlertStatus.OPEN);
        dto.setCreatedAt(TIMESTAMP);
        dto.setDescription("Suspicious activity detected during night hours for entity ID: " + ACCOUNT_ID);
        return dto;
    }

    public static AlertDetailedViewDto resolvedAlertDetailedViewDto() {
        AlertDetailedViewDto dto = alertDetailedViewDto();
        dto.setStatus(AlertStatus.RESOLVED);
        return dto;
    }
}
