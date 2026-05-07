package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.metrics.CurrencyMetricsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CurrencyService {

    private final CurrencyRepository currencyRepository;
    private final CurrencyMetricsService metrics;

    public CurrencyService(CurrencyRepository currencyRepository, CurrencyMetricsService metrics) {
        this.currencyRepository = currencyRepository;
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public Currency findById(Long id) {
        return currencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Currency not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public Currency findByCode(String code) {
        return currencyRepository.findByCodeIgnoreCase(normalizeCode(code))
                .orElseThrow(() -> new ResourceNotFoundException("Currency not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public List<Currency> findAll() {
        return currencyRepository.findAll();
    }

    @Transactional
    public Currency create(Currency currency) {
        String normalizedCode = normalizeCode(currency.getCode());
        currency.setCode(normalizedCode);

        currencyRepository.findByCodeIgnoreCase(normalizedCode).ifPresent(existing -> {
            throw new IllegalArgumentException("Currency already exists with code: " + normalizedCode);
        });

        Currency saved = currencyRepository.save(currency);
        metrics.currencyCreated();
        return saved;
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        currencyRepository.deleteById(id);
        metrics.currencyDeleted();
    }

    private String normalizeCode(String code) {
        return code.toUpperCase(Locale.ROOT);
    }
}
