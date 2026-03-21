package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class AuditLogInMemoryRepository implements AuditLogRepository {

	private final Map<Long, AuditLog> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

	@Override
    public Optional<AuditLog> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<AuditLog> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public AuditLog save(AuditLog auditLog) {
        if (auditLog.getId() == null) {
            auditLog.setId(idGenerator.getAndIncrement());
        }
        store.put(auditLog.getId(), auditLog);
        return auditLog;
    }

    @Override
    public List<AuditLog> findByEntityIdAndEntityType(Long entityId, String entityType) {
        return store.values().stream()
                .filter(log -> log.getEntityId().equals(entityId) && log.getEntityType().equalsIgnoreCase(entityType))
                .toList();
    }
}
