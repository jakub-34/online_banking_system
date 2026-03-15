package cz.muni.fi.pa165.banking.account.data.repository;

import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class BankAccountInMemoryRepository implements BankAccountRepository {

    private final Map<Long, BankAccount> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Optional<BankAccount> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<BankAccount> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public BankAccount save(BankAccount bankAccount) {
        if (bankAccount.getId() == null) {
            bankAccount.setId(idGenerator.getAndIncrement());
        }
        store.put(bankAccount.getId(), bankAccount);
        return bankAccount;
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }

    @Override
    public List<BankAccount> findByCustomerId(Long customerId) {
        return store.values().stream()
                .filter(a -> a.getCustomerId() != null && a.getCustomerId().equals(customerId))
                .toList();
    }
}
