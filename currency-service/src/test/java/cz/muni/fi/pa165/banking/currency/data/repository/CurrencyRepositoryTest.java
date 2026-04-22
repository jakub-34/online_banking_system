package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CurrencyRepositoryTest {

    @Autowired
    private CurrencyRepository currencyRepository;

    @Test
    void save_validCurrency_persistsAndGeneratesId() {
        Currency currency = new Currency("CZK", "Czech Koruna", "CZK");

        Currency saved = currencyRepository.save(currency);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCode()).isEqualTo("CZK");
    }

    @Test
    void findById_existingCurrency_returnsCurrency() {
        Currency saved = currencyRepository.save(new Currency("EUR", "Euro", "EUR"));

        Optional<Currency> found = currencyRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Euro");
    }

    @Test
    void findById_nonExistingCurrency_returnsEmpty() {
        Optional<Currency> found = currencyRepository.findById(999L);

        assertThat(found).isEmpty();
    }

    @Test
    void findByCodeIgnoreCase_existingCode_returnsCurrency() {
        currencyRepository.save(new Currency("USD", "US Dollar", "$"));

        Optional<Currency> found = currencyRepository.findByCodeIgnoreCase("usd");

        assertThat(found).isPresent();
        assertThat(found.get().getCode()).isEqualTo("USD");
    }

    @Test
    void findByCodeIgnoreCase_nonExistingCode_returnsEmpty() {
        Optional<Currency> found = currencyRepository.findByCodeIgnoreCase("gbp");

        assertThat(found).isEmpty();
    }

    @Test
    void findByNameContainingIgnoreCase_matchingCurrencies_returnsList() {
        currencyRepository.save(new Currency("CZK", "Czech Crown", "CZK"));
        currencyRepository.save(new Currency("NOK", "Norwegian Crown", "NOK"));
        currencyRepository.save(new Currency("USD", "US Dollar", "$"));

        List<Currency> result = currencyRepository.findByNameContainingIgnoreCase("crow");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Currency::getCode).containsExactlyInAnyOrder("CZK", "NOK");
    }

    @Test
    void findByNameContainingIgnoreCase_noMatches_returnsEmptyList() {
        currencyRepository.save(new Currency("EUR", "Euro", "EUR"));

        List<Currency> result = currencyRepository.findByNameContainingIgnoreCase("yen");

        assertThat(result).isEmpty();
    }

    @Test
    void findAll_multipleCurrencies_returnsAll() {
        currencyRepository.save(new Currency("EUR", "Euro", "EUR"));
        currencyRepository.save(new Currency("USD", "US Dollar", "$"));

        List<Currency> result = currencyRepository.findAll();

        assertThat(result).hasSize(2);
    }

    @Test
    void deleteById_existingCurrency_removesCurrency() {
        Currency saved = currencyRepository.save(new Currency("GBP", "British Pound", "GBP"));

        currencyRepository.deleteById(saved.getId());

        assertThat(currencyRepository.findById(saved.getId())).isEmpty();
    }
}
