package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.metrics.AuditMetricsService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

	private final AuditLogRepository auditLogRepository;
	private final AlertEngineService alertEngineService;
    private final AuditMetricsService auditMetricsService;

    public AuditLogService(AuditLogRepository auditLogRepository, AlertEngineService alertEngineService, AuditMetricsService auditMetricsService) {
        this.auditLogRepository = auditLogRepository;
        this.alertEngineService = alertEngineService;
        this.auditMetricsService = auditMetricsService;
    }

    public AuditLog saveLog(AuditLog auditLog) {
		
        try {
            alertEngineService.evaluate(auditLog);
        } catch (Exception e) {
            log.error("AlertEngine encountered an error. The log will still be saved. Error: {}", e.getMessage(), e);
        }

        AuditLog savedLog = auditLogRepository.save(auditLog);
        auditMetricsService.auditLogCreated();
        return savedLog;
    }

    public Page<AuditLog> findAllLogs(Pageable pageable) {
        return auditLogRepository.findAll(pageable);
    }

    public AuditLog findLogById(Long id) {
        return auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Audit log with ID " + id + " not found"));
    }

    public List<AuditLog> findLogsByEntity(Long entityId, String entityType) {
        try {
            EntityType typeEnum = EntityType.valueOf(entityType.toUpperCase());
            return auditLogRepository.findByEntityIdAndEntityType(entityId, typeEnum);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid entity type requested: {}", entityType);
    
            throw new IllegalArgumentException("Invalid entity type: " + entityType + 
                    ". Supported types are: " + java.util.Arrays.toString(EntityType.values()));
        }
    }
}
