package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Repository
public class TransactionInMemoryRepository implements TransactionRepository {

    private final Map<Long, Transaction> storage = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(1);

    @Override
    public Optional<Transaction> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public Transaction save(Transaction transaction) {
        if (transaction.getId() == null) {
            transaction.setId(idSequence.getAndIncrement());
        }
        storage.put(transaction.getId(), transaction);
        return transaction;
    }

    @Override
    public void deleteById(Long id) {
        storage.remove(id);
    }

    @Override
    public List<Transaction> findBySourceAccountId(Long accountId) {
        return storage.values().stream()
                .filter(t -> Objects.equals(t.getSourceAccountId(), accountId))
                .collect(Collectors.toList());
    }

    @Override
    public List<Transaction> findByDestinationAccountId(Long accountId) {
        return storage.values().stream()
                .filter(t -> Objects.equals(t.getDestinationAccountId(), accountId))
                .collect(Collectors.toList());
    }
}
