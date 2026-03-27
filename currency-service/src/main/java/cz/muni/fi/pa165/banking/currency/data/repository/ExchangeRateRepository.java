package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;

import java.util.List;
import java.util.Optional;

public interface ExchangeRateRepository {

    Optional<ExchangeRate> findById(Long id);

    Optional<ExchangeRate> findByFromAndTo(String fromCurrencyCode, String toCurrencyCode);

    List<ExchangeRate> findAll();

    ExchangeRate save(ExchangeRate exchangeRate);

    void deleteById(Long id);
}
