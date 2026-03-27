package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;

import java.util.List;
import java.util.Optional;

public interface CurrencyRepository {

    Optional<Currency> findById(Long id);

    Optional<Currency> findByCode(String code);

    List<Currency> findAll();

    Currency save(Currency currency);

    void deleteById(Long id);
}
