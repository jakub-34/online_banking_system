package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CurrencyRepository extends JpaRepository<Currency, Long> {

    Optional<Currency> findByCodeIgnoreCase(String code);

    List<Currency> findByNameContainingIgnoreCase(String namePart);

    default Optional<Currency> findByCode(String code) {
        return findByCodeIgnoreCase(code);
    }
}
