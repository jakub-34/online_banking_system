package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.util.AuditConstants;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlertEngineService {
	
	private final AlertService alertService;
    private final AuditLogRepository auditLogRepository;

    @Value("${audit.alert.high-velocity-threshold:3}")
    private int highVelocityThreshold;

	public AlertEngineService(AlertService alertService, AuditLogRepository auditLogRepository) {
        this.alertService = alertService;
        this.auditLogRepository = auditLogRepository;
    }

	public void evaluate(AuditLog log) {

        if (log.getTimestamp() == null) {
            log.setTimestamp(LocalDateTime.now());
        }
        // We are only interested in logs that relate to bank accounts and transactions
        if (log.getEntityType() != EntityType.ACCOUNT && log.getEntityType() != EntityType.TRANSACTION) {
            return;
        }

        checkNightTimeRule(log);
        checkVelocityRule(log);
    }

	private void checkNightTimeRule(AuditLog log) {
        int hour = log.getTimestamp().getHour();
        if (hour >= 0 && hour < 5) {
            Alert alert = new Alert();
            alert.setAccountId(log.getEntityId());
            alert.setRuleType("NIGHT_TIME_ACTIVITY");
            alert.setSeverity(AlertSeverity.LOW);
            alert.setDescription("Suspicious activity detected during night hours (00:00 - 05:00) for entity ID: " + log.getEntityId());
            
            alertService.createAlert(alert);
        }
    }

	private void checkVelocityRule(AuditLog log) {
        // Get all logs for the same entity (account or transaction)
        List<AuditLog> history = auditLogRepository.findByEntityIdAndEntityType(log.getEntityId(), log.getEntityType());
        
        // Count how many actions occurred in the last minute (including the current one)
        LocalDateTime oneMinuteAgo = log.getTimestamp().minusMinutes(1);
        long recentActionsCount = history.stream()
                .filter(pastLog -> pastLog.getTimestamp().isAfter(oneMinuteAgo))
                .count();

        // If there are more than 3 actions in the last minute (including the current one), trigger an alert
        if (recentActionsCount >= highVelocityThreshold) {
            Alert alert = new Alert();
            alert.setAccountId(log.getEntityId());
            alert.setRuleType("HIGH_VELOCITY_ACTIVITY");
            alert.setSeverity(AlertSeverity.HIGH);
            alert.setDescription("High frequency of actions detected! " + (recentActionsCount + 1) + " actions in the last minute for entity ID: " + log.getEntityId());
            
            alertService.createAlert(alert);
        }
    }
}
