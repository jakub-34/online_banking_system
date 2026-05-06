package cz.muni.fi.pa165.banking.audit.metrics;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

@Service
public class AuditMetricsService {

    private final Counter auditLogsCreatedCounter;
    private final Counter auditMessagesProcessedCounter;
    private final Counter auditMessagesFailedCounter;
    private final Counter alertsCreatedCounter;

    public AuditMetricsService(
            MeterRegistry meterRegistry,
            AuditLogRepository auditLogRepository,
            AlertRepository alertRepository
    ) {
        this.auditLogsCreatedCounter = Counter.builder("audit_logs_created")
                .description("Total number of audit logs created by audit-service")
                .register(meterRegistry);
        this.auditMessagesProcessedCounter = Counter.builder("audit_messages_processed")
                .description("Total number of audit JMS messages processed successfully")
                .register(meterRegistry);
        this.auditMessagesFailedCounter = Counter.builder("audit_messages_failed")
                .description("Total number of audit JMS messages that failed processing")
                .register(meterRegistry);
        this.alertsCreatedCounter = Counter.builder("audit_alerts_created")
                .description("Total number of alerts created by audit-service")
                .register(meterRegistry);

        meterRegistry.gauge("audit_logs_current", auditLogRepository, AuditLogRepository::count);
        meterRegistry.gauge("audit_alerts_current", alertRepository, AlertRepository::count);
        meterRegistry.gauge("audit_alerts_open_current", alertRepository,
                repository -> repository.findByStatus(AlertStatus.OPEN).size());
    }

    public void auditLogCreated() {
        auditLogsCreatedCounter.increment();
    }

    public void auditMessageProcessed() {
        auditMessagesProcessedCounter.increment();
    }

    public void auditMessageFailed() {
        auditMessagesFailedCounter.increment();
    }

    public void alertCreated() {
        alertsCreatedCounter.increment();
    }
}
