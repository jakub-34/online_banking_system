package cz.muni.fi.pa165.banking.currency.service;

import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.data.repository.ExchangeRateRepository;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.metrics.CurrencyMetricsService;
import cz.muni.fi.pa165.banking.currency.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExchangeRateServiceTest {

    @Mock
    private ExchangeRateRepository exchangeRateRepository;

    @Mock
    private CurrencyRepository currencyRepository;

    @Mock
    private CurrencyMetricsService metrics;

    @InjectMocks
    private ExchangeRateService exchangeRateService;

    private ExchangeRate testRate;

    @BeforeEach
    void setUp() {
        testRate = TestDataFactory.exchangeRateCzkToEur();
    }

    @Test
    void findById_ExistingId_ReturnsExchangeRate() {
        when(exchangeRateRepository.findById(1L)).thenReturn(Optional.of(testRate));

        ExchangeRate result = exchangeRateService.findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getFromCurrencyCode()).isEqualTo("CZK");
        assertThat(result.getToCurrencyCode()).isEqualTo("EUR");
    }

    @Test
    void findById_NonExistingId_ThrowsResourceNotFoundException() {
        when(exchangeRateRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> exchangeRateService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Exchange rate not found with id: 99");
    }

    @Test
    void findByFromAndTo_ExistingCodes_ReturnsExchangeRate() {
        when(exchangeRateRepository.findTopByFromCurrency_CodeIgnoreCaseAndToCurrency_CodeIgnoreCaseOrderByFetchedAtDesc("CZK", "EUR"))
                .thenReturn(Optional.of(testRate));

        ExchangeRate result = exchangeRateService.findByFromAndTo("czk", "eur");

        assertThat(result).isNotNull();
        assertThat(result.getRate()).isEqualTo(new BigDecimal("0.04"));
    }

    @Test
    void findAll_ReturnsListOfExchangeRates() {
        when(exchangeRateRepository.findAll()).thenReturn(List.of(testRate));

        List<ExchangeRate> results = exchangeRateService.findAll();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getFromCurrencyCode()).isEqualTo("CZK");
    }

    @Test
    void save_NormalizesCodesSetsTimestampAndSavesRate() {
        when(currencyRepository.findByCodeIgnoreCase("CZK")).thenReturn(Optional.of(TestDataFactory.currencyCzk()));
        when(currencyRepository.findByCodeIgnoreCase("EUR")).thenReturn(Optional.of(TestDataFactory.currencyEur()));
        when(exchangeRateRepository.save(any(ExchangeRate.class))).thenAnswer(inv -> inv.getArgument(0));

        ExchangeRateCreateDto dto = new ExchangeRateCreateDto();
        dto.setFromCurrencyCode("czk");
        dto.setToCurrencyCode("eur");
        dto.setRate(new BigDecimal("0.04"));

        ExchangeRate savedRate = exchangeRateService.save(dto);

        assertThat(savedRate).isNotNull();
        assertThat(savedRate.getFetchedAt()).isNotNull();
        assertThat(savedRate.getFromCurrencyCode()).isEqualTo("CZK");
        assertThat(savedRate.getToCurrencyCode()).isEqualTo("EUR");
        verify(exchangeRateRepository, times(1)).save(any(ExchangeRate.class));
    }

    @Test
    void save_missingCurrency_throwsIllegalArgumentException() {
        ExchangeRateCreateDto dto = new ExchangeRateCreateDto();
        dto.setFromCurrencyCode("CZK");
        dto.setToCurrencyCode("EUR");
        dto.setRate(new BigDecimal("0.04"));

        when(currencyRepository.findByCodeIgnoreCase("CZK")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> exchangeRateService.save(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency does not exist with code: CZK");
    }

    @Test
    void convert_DifferentCurrencies_CalculatesCorrectlyAndRounds() {
        when(exchangeRateRepository.findTopByFromCurrency_CodeIgnoreCaseAndToCurrency_CodeIgnoreCaseOrderByFetchedAtDesc("CZK", "EUR"))
                .thenReturn(Optional.of(testRate));

        BigDecimal amount = new BigDecimal("100");
        BigDecimal result = exchangeRateService.convert("czk", "eur", amount);

        assertThat(result).isEqualTo(new BigDecimal("4.00"));
    }

    @Test
    void convert_SameCurrencies_ValidatesCurrencyExistsAndReturnsOriginalAmount() {
        BigDecimal amount = new BigDecimal("100.50");
        when(currencyRepository.findByCodeIgnoreCase("CZK")).thenReturn(Optional.of(TestDataFactory.currencyCzk()));

        BigDecimal result = exchangeRateService.convert("CZK", "czk", amount);

        assertThat(result).isEqualTo(new BigDecimal("100.50"));
        verify(currencyRepository).findByCodeIgnoreCase("CZK");
        verify(exchangeRateRepository, never())
                .findTopByFromCurrency_CodeIgnoreCaseAndToCurrency_CodeIgnoreCaseOrderByFetchedAtDesc(anyString(), anyString());
    }

    @Test
    void deleteById_ExistingId_DeletesRate() {
        when(exchangeRateRepository.findById(1L)).thenReturn(Optional.of(testRate));

        exchangeRateService.deleteById(1L);

        verify(exchangeRateRepository, times(1)).deleteById(1L);
    }
}
