package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
public class ScheduledPaymentInMemoryRepository implements ScheduledPaymentRepository {
    
    private final Map<Long, ScheduledPayment> storage = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(1);

    @Override
    public Optional<ScheduledPayment> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<ScheduledPayment> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public ScheduledPayment save(ScheduledPayment scheduledPayment) {
        if (scheduledPayment.getId() == null) {
            scheduledPayment.setId(idSequence.getAndIncrement());
        }
        storage.put(scheduledPayment.getId(), scheduledPayment);
        return scheduledPayment;
    }

    @Override
    public void deleteById(Long id) {
        storage.remove(id);
    }

    @Override
    public List<ScheduledPayment> findBySourceAccountId(Long accountId) {
        return storage.values().stream()
                .filter(sp -> Objects.equals(sp.getSourceAccountId(), accountId))
                .collect(Collectors.toList());
    }
}
