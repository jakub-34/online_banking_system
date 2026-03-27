package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import java.util.List;
import java.util.Optional;

public interface AuditLogRepository {
	
	Optional<AuditLog> findById(Long id);
    List<AuditLog> findAll();
    AuditLog save(AuditLog auditLog);
    
    List<AuditLog> findByEntityIdAndEntityType(Long entityId, String entityType);
}
