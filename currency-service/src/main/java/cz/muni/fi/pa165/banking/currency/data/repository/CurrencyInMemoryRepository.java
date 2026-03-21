package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class CurrencyInMemoryRepository implements CurrencyRepository {

    private final Map<Long, Currency> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Optional<Currency> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Currency> findByCode(String code) {
        return store.values().stream()
                .filter(c -> c.getCode() != null && c.getCode().equalsIgnoreCase(code))
                .findFirst();
    }

    @Override
    public List<Currency> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public Currency save(Currency currency) {
        if (currency.getId() == null) {
            currency.setId(idGenerator.getAndIncrement());
        }
        store.put(currency.getId(), currency);
        return currency;
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }
}
