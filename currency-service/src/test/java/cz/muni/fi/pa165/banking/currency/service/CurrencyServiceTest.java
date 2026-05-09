package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.metrics.CurrencyMetricsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CurrencyServiceTest {

    @Mock
    private CurrencyRepository currencyRepository;

    @Mock
    private CurrencyMetricsService metrics;

    @InjectMocks
    private CurrencyService currencyService;

    @Test
    void findById_currencyFound_returnsCurrency() {
        Currency currency = new Currency("USD", "US Dollar", "$");
        currency.setId(1L);
        Mockito.when(currencyRepository.findById(1L)).thenReturn(Optional.of(currency));

        Currency result = currencyService.findById(1L);

        assertThat(result).isEqualTo(currency);
    }

    @Test
    void findById_currencyNotFound_throwsResourceNotFoundException() {
        Mockito.when(currencyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> currencyService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Currency not found with id: 99");
    }

    @Test
    void findByCode_normalizesInputAndReturnsCurrency() {
        Currency currency = new Currency("USD", "US Dollar", "$");
        currency.setId(1L);
        Mockito.when(currencyRepository.findByCodeIgnoreCase("USD")).thenReturn(Optional.of(currency));

        Currency result = currencyService.findByCode("usd");

        assertThat(result).isEqualTo(currency);
    }

    @Test
    void findAll_returnsAllCurrencies() {
        List<Currency> currencies = List.of(
                new Currency("USD", "US Dollar", "$"),
                new Currency("EUR", "Euro", "EUR")
        );
        Mockito.when(currencyRepository.findAll()).thenReturn(currencies);

        List<Currency> result = currencyService.findAll();

        assertThat(result).hasSize(2);
    }

    @Test
    void create_newCurrency_normalizesAndSavesCurrency() {
        Currency currency = new Currency("czk", "Czech Koruna", "CZK");
        Mockito.when(currencyRepository.findByCodeIgnoreCase("CZK")).thenReturn(Optional.empty());
        Mockito.when(currencyRepository.save(currency)).thenAnswer(inv -> {
            Currency saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        Currency result = currencyService.create(currency);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCode()).isEqualTo("CZK");
        verify(currencyRepository).findByCodeIgnoreCase("CZK");
    }

    @Test
    void create_duplicateCode_throwsIllegalArgumentException() {
        Currency existing = new Currency("USD", "US Dollar", "$");
        existing.setId(1L);
        Mockito.when(currencyRepository.findByCodeIgnoreCase("USD")).thenReturn(Optional.of(existing));

        Currency duplicate = new Currency("usd", "United States Dollar", "$");

        assertThatThrownBy(() -> currencyService.create(duplicate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency already exists with code: USD");
    }
}
