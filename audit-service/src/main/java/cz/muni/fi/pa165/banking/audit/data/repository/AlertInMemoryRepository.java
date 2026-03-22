package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class AlertInMemoryRepository implements AlertRepository {

	private final Map<Long, Alert> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

	@Override
    public Optional<Alert> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Alert> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public Alert save(Alert alert) {
        if (alert.getId() == null) {
            alert.setId(idGenerator.getAndIncrement());
        }
        store.put(alert.getId(), alert);
        return alert;
    }

    @Override
    public List<Alert> findByStatus(AlertStatus status) {
        return store.values().stream()
                .filter(alert -> alert.getStatus() == status)
                .toList();
    }
}
