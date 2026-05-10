package cz.muni.fi.pa165.banking.currency.admin;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.data.repository.ExchangeRateRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Admin operations for development and the showcase scenario:
 * - clear()  truncates exchange_rates then currencies (FK order).
 * - reseed() clears and re-inserts the same baseline as 002_seed_data.xml.
 * Both operations are guarded by SCOPE_test_write in SecurityConfig.
 */
@Service
public class AdminDataService {

    private final CurrencyRepository currencyRepository;
    private final ExchangeRateRepository exchangeRateRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminDataService(CurrencyRepository currencyRepository,
                            ExchangeRateRepository exchangeRateRepository) {
        this.currencyRepository = currencyRepository;
        this.exchangeRateRepository = exchangeRateRepository;
    }

    @Transactional
    public void clear() {
        exchangeRateRepository.deleteAllInBatch();
        currencyRepository.deleteAllInBatch();
        entityManager.createNativeQuery("ALTER TABLE exchange_rates ALTER COLUMN id RESTART WITH 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE currencies ALTER COLUMN id RESTART WITH 1").executeUpdate();
    }

    @Transactional
    public void reseed() {
        clear();

        List<Currency> currencies = currencyRepository.saveAll(List.of(
                new Currency("EUR", "Euro",             "€"),
                new Currency("USD", "US Dollar",        "$"),
                new Currency("CZK", "Czech Koruna",     "Kč"),
                new Currency("GBP", "British Pound",    "£"),
                new Currency("CHF", "Swiss Franc",      "Fr"),
                new Currency("JPY", "Japanese Yen",     "¥"),
                new Currency("PLN", "Polish Zloty",     "zł"),
                new Currency("HUF", "Hungarian Forint", "Ft")
        ));

        Map<String, Currency> byCode = currencies.stream()
                .collect(Collectors.toMap(Currency::getCode, Function.identity()));

        LocalDateTime fetchedAt = LocalDateTime.of(2024, 11, 1, 12, 0);

        exchangeRateRepository.saveAll(List.of(
                rate(byCode, "EUR", "CZK", "25.30",       fetchedAt),
                rate(byCode, "CZK", "EUR", "0.039526",    fetchedAt),
                rate(byCode, "EUR", "USD", "1.0850",      fetchedAt),
                rate(byCode, "USD", "EUR", "0.921659",    fetchedAt),
                rate(byCode, "GBP", "EUR", "1.1680",      fetchedAt),
                rate(byCode, "EUR", "GBP", "0.856164",    fetchedAt),
                rate(byCode, "CHF", "EUR", "1.0540",      fetchedAt),
                rate(byCode, "EUR", "CHF", "0.948764",    fetchedAt),
                rate(byCode, "USD", "CZK", "23.3180",     fetchedAt),
                rate(byCode, "CZK", "USD", "0.042886",    fetchedAt),
                rate(byCode, "PLN", "EUR", "0.2320",      fetchedAt),
                rate(byCode, "EUR", "PLN", "4.3103",      fetchedAt)
        ));
    }

    private static ExchangeRate rate(Map<String, Currency> byCode,
                                     String from, String to,
                                     String rateValue, LocalDateTime fetchedAt) {
        ExchangeRate r = new ExchangeRate();
        r.setFromCurrency(byCode.get(from));
        r.setToCurrency(byCode.get(to));
        r.setRate(new BigDecimal(rateValue));
        r.setFetchedAt(fetchedAt);
        return r;
    }
}
