package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.data.repository.ExchangeRateRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.metrics.CurrencyMetricsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;
    private final CurrencyRepository currencyRepository;
    private final CurrencyMetricsService metrics;

    public ExchangeRateService(
            ExchangeRateRepository exchangeRateRepository,
            CurrencyRepository currencyRepository,
            CurrencyMetricsService metrics
    ) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.currencyRepository = currencyRepository;
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public ExchangeRate findById(Long id) {
        return exchangeRateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange rate not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public ExchangeRate findByFromAndTo(String fromCurrencyCode, String toCurrencyCode) {
        String normalizedFrom = normalizeCode(fromCurrencyCode);
        String normalizedTo = normalizeCode(toCurrencyCode);

        return exchangeRateRepository
                .findTopByFromCurrency_CodeIgnoreCaseAndToCurrency_CodeIgnoreCaseOrderByFetchedAtDesc(normalizedFrom, normalizedTo)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exchange rate not found for: " + fromCurrencyCode + " -> " + toCurrencyCode));
    }

    @Transactional(readOnly = true)
    public List<ExchangeRate> findAll() {
        return exchangeRateRepository.findAll();
    }

    @Transactional
    public ExchangeRate save(ExchangeRateCreateDto dto) {
        String normalizedFrom = normalizeCode(dto.getFromCurrencyCode());
        String normalizedTo = normalizeCode(dto.getToCurrencyCode());

        Currency fromCurrency = findCurrencyByCode(normalizedFrom);
        Currency toCurrency = findCurrencyByCode(normalizedTo);

        ExchangeRate exchangeRate = new ExchangeRate();
        exchangeRate.setFromCurrency(fromCurrency);
        exchangeRate.setToCurrency(toCurrency);
        exchangeRate.setRate(dto.getRate());
        exchangeRate.setFetchedAt(LocalDateTime.now());

        ExchangeRate saved = exchangeRateRepository.save(exchangeRate);
        metrics.rateCreated();
        return saved;
    }

    @Transactional(readOnly = true)
    public BigDecimal convert(String fromCurrencyCode, String toCurrencyCode, BigDecimal amount) {
        String normalizedFrom = normalizeCode(fromCurrencyCode);
        String normalizedTo = normalizeCode(toCurrencyCode);

        if (normalizedFrom.equals(normalizedTo)) {
            findCurrencyByCode(normalizedFrom);
            return amount;
        }

        ExchangeRate rate = findByFromAndTo(normalizedFrom, normalizedTo);
        metrics.conversionPerformed();
        return amount.multiply(rate.getRate()).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        exchangeRateRepository.deleteById(id);
        metrics.rateDeleted();
    }

    private Currency findCurrencyByCode(String currencyCode) {
        return currencyRepository.findByCodeIgnoreCase(currencyCode)
                .orElseThrow(() -> new IllegalArgumentException("Currency does not exist with code: " + currencyCode));
    }

    private String normalizeCode(String code) {
        return code.toUpperCase(Locale.ROOT);
    }
}
