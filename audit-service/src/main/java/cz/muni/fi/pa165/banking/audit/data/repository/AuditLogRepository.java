package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    
    List<AuditLog> findByEntityIdAndEntityType(Long entityId, EntityType entityType);
    
    List<AuditLog> findByEntityTypeOrderByTimestampDesc(EntityType entityType);

    List<AuditLog> findByTimestampAfter(LocalDateTime date);

    @Query("""
            SELECT log
            FROM AuditLog log
            WHERE log.timestamp > :cutoffDate
              AND (
                    :accountId IS NULL
                    OR (log.entityType = cz.muni.fi.pa165.banking.audit.data.enums.EntityType.ACCOUNT
                        AND log.entityId = :accountId)
                    OR (log.entityType = cz.muni.fi.pa165.banking.audit.data.enums.EntityType.TRANSACTION
                        AND log.details IS NOT NULL
                        AND (
                            replace(log.details, ' ', '') LIKE :sourceAccountMiddlePattern
                            OR replace(log.details, ' ', '') LIKE :sourceAccountEndPattern
                            OR replace(log.details, ' ', '') LIKE :destinationAccountMiddlePattern
                            OR replace(log.details, ' ', '') LIKE :destinationAccountEndPattern
                        ))
              )
            """)
    List<AuditLog> findReportLogs(
            @Param("cutoffDate") LocalDateTime cutoffDate,
            @Param("accountId") Long accountId,
            @Param("sourceAccountMiddlePattern") String sourceAccountMiddlePattern,
            @Param("sourceAccountEndPattern") String sourceAccountEndPattern,
            @Param("destinationAccountMiddlePattern") String destinationAccountMiddlePattern,
            @Param("destinationAccountEndPattern") String destinationAccountEndPattern);
}
