package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    
    List<AuditLog> findByEntityIdAndEntityType(Long entityId, EntityType entityType);
    
    List<AuditLog> findByEntityTypeOrderByTimestampDesc(EntityType entityType);

    List<AuditLog> findByTimestampAfter(LocalDateTime date);
}