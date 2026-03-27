package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.data.repository.ExchangeRateRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;

    @Autowired
    public ExchangeRateService(ExchangeRateRepository exchangeRateRepository) {
        this.exchangeRateRepository = exchangeRateRepository;
    }

    public ExchangeRate findById(Long id) {
        return exchangeRateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exchange rate not found with id: " + id));
    }

    public ExchangeRate findByFromAndTo(String fromCurrencyCode, String toCurrencyCode) {
        return exchangeRateRepository.findByFromAndTo(fromCurrencyCode, toCurrencyCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exchange rate not found for: " + fromCurrencyCode + " -> " + toCurrencyCode));
    }

    public List<ExchangeRate> findAll() {
        return exchangeRateRepository.findAll();
    }

    public ExchangeRate save(ExchangeRate exchangeRate) {
        exchangeRate.setFetchedAt(LocalDateTime.now());
        return exchangeRateRepository.save(exchangeRate);
    }

    public BigDecimal convert(String fromCurrencyCode, String toCurrencyCode, BigDecimal amount) {
        if (fromCurrencyCode.equalsIgnoreCase(toCurrencyCode)) {
            return amount;
        }
        ExchangeRate rate = findByFromAndTo(fromCurrencyCode, toCurrencyCode);
        return amount.multiply(rate.getRate()).setScale(2, RoundingMode.HALF_UP);
    }

    public void deleteById(Long id) {
        findById(id);
        exchangeRateRepository.deleteById(id);
    }
}
