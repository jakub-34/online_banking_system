package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class ExchangeRateInMemoryRepository implements ExchangeRateRepository {

    private final Map<Long, ExchangeRate> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Optional<ExchangeRate> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<ExchangeRate> findByFromAndTo(String fromCurrencyCode, String toCurrencyCode) {
        return store.values().stream()
                .filter(r -> r.getFromCurrencyCode().equalsIgnoreCase(fromCurrencyCode) &&
                        r.getToCurrencyCode().equalsIgnoreCase(toCurrencyCode))
                .findFirst();
    }

    @Override
    public List<ExchangeRate> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public ExchangeRate save(ExchangeRate exchangeRate) {
        if (exchangeRate.getId() == null) {
            exchangeRate.setId(idGenerator.getAndIncrement());
        }
        store.put(exchangeRate.getId(), exchangeRate);
        return exchangeRate;
    }

    @Override
    public void deleteById(Long id) {
        store.remove(id);
    }
}
