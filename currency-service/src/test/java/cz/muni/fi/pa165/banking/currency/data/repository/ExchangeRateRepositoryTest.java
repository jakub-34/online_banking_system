package cz.muni.fi.pa165.banking.currency.data.repository;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ExchangeRateRepositoryTest {

    @Autowired
    private ExchangeRateRepository exchangeRateRepository;

    private ExchangeRate createRate(String from, String to, String rate) {
        ExchangeRate exchangeRate = new ExchangeRate();
        exchangeRate.setFromCurrencyCode(from);
        exchangeRate.setToCurrencyCode(to);
        exchangeRate.setRate(new BigDecimal(rate));
        return exchangeRateRepository.save(exchangeRate);
    }

    @Test
    void save_validExchangeRate_persistsAndGeneratesId() {
        ExchangeRate saved = createRate("CZK", "EUR", "0.04");

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getFetchedAt()).isNotNull();
    }

    @Test
    void findById_existingExchangeRate_returnsExchangeRate() {
        ExchangeRate saved = createRate("EUR", "USD", "1.12");

        Optional<ExchangeRate> found = exchangeRateRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getRate()).isEqualByComparingTo("1.12");
    }

    @Test
    void findById_nonExistingExchangeRate_returnsEmpty() {
        Optional<ExchangeRate> found = exchangeRateRepository.findById(999L);

        assertThat(found).isEmpty();
    }

    @Test
    void findByFromCurrencyCodeIgnoreCaseAndToCurrencyCodeIgnoreCase_existingPair_returnsExchangeRate() {
        createRate("CZK", "EUR", "0.04");

        Optional<ExchangeRate> found = exchangeRateRepository
                .findByFromCurrencyCodeIgnoreCaseAndToCurrencyCodeIgnoreCase("czk", "eur");

        assertThat(found).isPresent();
        assertThat(found.get().getRate()).isEqualByComparingTo("0.04");
    }

    @Test
    void findByFromCurrencyCodeIgnoreCase_matchingRates_returnsList() {
        createRate("CZK", "EUR", "0.04");
        createRate("CZK", "USD", "0.05");
        createRate("EUR", "USD", "1.12");

        List<ExchangeRate> result = exchangeRateRepository.findByFromCurrencyCodeIgnoreCase("czk");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(ExchangeRate::getToCurrencyCode).containsExactlyInAnyOrder("EUR", "USD");
    }

    @Test
    void findByFromCurrencyCodeIgnoreCase_noMatches_returnsEmptyList() {
        createRate("EUR", "USD", "1.12");

        List<ExchangeRate> result = exchangeRateRepository.findByFromCurrencyCodeIgnoreCase("gbp");

        assertThat(result).isEmpty();
    }

    @Test
    void findByToCurrencyCodeIgnoreCase_matchingRates_returnsList() {
        createRate("CZK", "EUR", "0.04");
        createRate("USD", "EUR", "0.92");
        createRate("EUR", "USD", "1.12");

        List<ExchangeRate> result = exchangeRateRepository.findByToCurrencyCodeIgnoreCase("eur");

        assertThat(result).hasSize(2);
        assertThat(result).extracting(ExchangeRate::getFromCurrencyCode).containsExactlyInAnyOrder("CZK", "USD");
    }

    @Test
    void findByToCurrencyCodeIgnoreCase_noMatches_returnsEmptyList() {
        createRate("EUR", "USD", "1.12");

        List<ExchangeRate> result = exchangeRateRepository.findByToCurrencyCodeIgnoreCase("czk");

        assertThat(result).isEmpty();
    }

    @Test
    void deleteById_existingExchangeRate_removesExchangeRate() {
        ExchangeRate saved = createRate("GBP", "CZK", "29.50");

        exchangeRateRepository.deleteById(saved.getId());

        assertThat(exchangeRateRepository.findById(saved.getId())).isEmpty();
    }
}
