package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    Optional<ExchangeRate> findByFromCurrencyCodeIgnoreCaseAndToCurrencyCodeIgnoreCase(
            String fromCurrencyCode,
            String toCurrencyCode
    );

    List<ExchangeRate> findByFromCurrencyCodeIgnoreCase(String fromCurrencyCode);

    List<ExchangeRate> findByToCurrencyCodeIgnoreCase(String toCurrencyCode);

    default Optional<ExchangeRate> findByFromAndTo(String fromCurrencyCode, String toCurrencyCode) {
        return findByFromCurrencyCodeIgnoreCaseAndToCurrencyCodeIgnoreCase(fromCurrencyCode, toCurrencyCode);
    }
}
