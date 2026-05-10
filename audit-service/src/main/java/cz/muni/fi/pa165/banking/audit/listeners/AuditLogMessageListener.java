package cz.muni.fi.pa165.banking.audit.listeners;

import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.mappers.AuditLogMapper;
import cz.muni.fi.pa165.banking.audit.metrics.AuditMetricsService;
import cz.muni.fi.pa165.banking.audit.service.AuditLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class AuditLogMessageListener {

    private static final Logger log = LoggerFactory.getLogger(AuditLogMessageListener.class);

    private final AuditLogService auditLogService;
    private final AuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;
    private final AuditMetricsService auditMetricsService;

    public AuditLogMessageListener(AuditLogService auditLogService, 
                                   AuditLogMapper auditLogMapper, 
                                   ObjectMapper objectMapper,
                                   AuditMetricsService auditMetricsService) {
        this.auditLogService = auditLogService;
        this.auditLogMapper = auditLogMapper;
        this.objectMapper = objectMapper;
        this.auditMetricsService = auditMetricsService;
    }


    @Transactional
    @JmsListener(destination = "${audit.queue.name}")
    public void onMessage(String messageJson) {
        log.info("Received asynchronous audit log message: {}", messageJson);
        try {
            // Deserialization JSON message to DTO
            AuditLogCreateDto dto = objectMapper.readValue(messageJson, AuditLogCreateDto.class);
            
            // Mapping DTO to Entity
            AuditLog entity = auditLogMapper.mapToEntity(dto);
            
            // Saving the audit log to the database
            auditLogService.saveLog(entity);
            auditMetricsService.auditMessageProcessed();
            
            log.debug("Successfully processed async audit log for entity: {}", entity.getEntityId());
        } catch (Exception e) {
            log.error("Failed to process audit log message from queue: {}", e.getMessage(), e);
            auditMetricsService.auditMessageFailed();
            // Exception will trigger transaction rollback, ensuring message is not lost and can be retried
            throw new RuntimeException("Error processing JMS message, triggering rollback", e);
        }
    }
}