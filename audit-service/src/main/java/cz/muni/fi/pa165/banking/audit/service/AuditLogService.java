package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuditLogService {

	private final AuditLogRepository auditLogRepository;
	private final AlertEngineService alertEngineService;

    public AuditLogService(AuditLogRepository auditLogRepository, AlertEngineService alertEngineService) {
        this.auditLogRepository = auditLogRepository;
        this.alertEngineService = alertEngineService;
    }

    public AuditLog saveLog(AuditLog log) {
		// Evaluate the log for potential alerts before saving
		alertEngineService.evaluate(log);

        return auditLogRepository.save(log);
    }

    public List<AuditLog> findAllLogs() {
        return auditLogRepository.findAll();
    }

    public AuditLog findLogById(Long id) {
        return auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Audit log with ID " + id + " not found"));
    }

    public List<AuditLog> findLogsByEntity(Long entityId, String entityType) {
        return auditLogRepository.findByEntityIdAndEntityType(entityId, entityType);
    }
}
