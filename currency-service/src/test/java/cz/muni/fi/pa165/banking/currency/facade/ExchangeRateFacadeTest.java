package cz.muni.fi.pa165.banking.currency.facade;

import cz.muni.fi.pa165.banking.currency.api.ConvertRequestDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.integration.AuditClient;
import cz.muni.fi.pa165.banking.currency.mappers.ExchangeRateMapper;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import cz.muni.fi.pa165.banking.currency.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExchangeRateFacadeTest {

    @Mock
    private ExchangeRateService exchangeRateService;

    @Mock
    private ExchangeRateMapper exchangeRateMapper;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private ExchangeRateFacade exchangeRateFacade;

    private ExchangeRate rate;
    private ExchangeRateDto rateDto;
    private ExchangeRateCreateDto rateCreateDto;

    @BeforeEach
    void setUp() {
        rate = TestDataFactory.exchangeRateCzkToEur();
        rateDto = TestDataFactory.exchangeRateDto();
        rateCreateDto = TestDataFactory.exchangeRateCreateDto();
    }

    @Test
    void findById_ReturnsMappedDto() {
        when(exchangeRateService.findById(1L)).thenReturn(rate);
        when(exchangeRateMapper.mapToDto(rate)).thenReturn(rateDto);

        ExchangeRateDto result = exchangeRateFacade.findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getFromCurrencyCode()).isEqualTo("CZK");
    }

    @Test
    void findByFromAndTo_ReturnsMappedDto() {
        when(exchangeRateService.findByFromAndTo("CZK", "EUR")).thenReturn(rate);
        when(exchangeRateMapper.mapToDto(rate)).thenReturn(rateDto);

        ExchangeRateDto result = exchangeRateFacade.findByFromAndTo("CZK", "EUR");

        assertThat(result).isNotNull();
        assertThat(result.getRate()).isEqualTo(new BigDecimal("0.04"));
        verifyNoInteractions(auditClient);
    }

    @Test
    void findAll_ReturnsMappedList() {
        when(exchangeRateService.findAll()).thenReturn(List.of(rate));
        when(exchangeRateMapper.mapToDtoList(List.of(rate))).thenReturn(List.of(rateDto));

        List<ExchangeRateDto> results = exchangeRateFacade.findAll();

        assertThat(results).hasSize(1);
        verifyNoInteractions(auditClient);
    }

    @Test
    void save_MapsAndSavesAndReturnsDto() {
        when(exchangeRateMapper.mapToEntity(rateCreateDto)).thenReturn(rate);
        when(exchangeRateService.save(rate)).thenReturn(rate);
        when(exchangeRateMapper.mapToDto(rate)).thenReturn(rateDto);

        ExchangeRateDto result = exchangeRateFacade.save(rateCreateDto);

        assertThat(result).isNotNull();
        verify(exchangeRateService).save(rate);
        verify(auditClient).logAction(
                "CURRENCY",
                rate.getId(),
                "EXCHANGE_RATE_CREATED",
                "currency-service",
                "pair: CZK -> EUR, rate: 0.04");
    }

    @Test
    void convert_DelegatesToService() {
        ConvertRequestDto request = TestDataFactory.convertRequestDto();
        BigDecimal expectedResult = new BigDecimal("40.00");
        
        when(exchangeRateService.convert("CZK", "EUR", new BigDecimal("1000.00"))).thenReturn(expectedResult);

        BigDecimal result = exchangeRateFacade.convert(request);

        assertThat(result).isEqualTo(expectedResult);
        verify(exchangeRateService).convert("CZK", "EUR", new BigDecimal("1000.00"));
        verifyNoInteractions(auditClient);
    }

    @Test
    void deleteById_CallsServiceAndPublishesAuditEvent() {
        when(exchangeRateService.findById(1L)).thenReturn(rate);

        exchangeRateFacade.deleteById(1L);

        verify(exchangeRateService, times(1)).deleteById(1L);
        verify(auditClient).logAction(
                "CURRENCY",
                rate.getId(),
                "EXCHANGE_RATE_DELETED",
                "currency-service",
                "pair: CZK -> EUR, rate: 0.04");
    }

    @Test
    void save_WhenAuditFails_PropagatesException() {
        when(exchangeRateMapper.mapToEntity(rateCreateDto)).thenReturn(rate);
        when(exchangeRateService.save(rate)).thenReturn(rate);
        doThrow(new RuntimeException("broker unavailable")).when(auditClient).logAction(
                "CURRENCY",
                rate.getId(),
                "EXCHANGE_RATE_CREATED",
                "currency-service",
                "pair: CZK -> EUR, rate: 0.04");

        assertThatThrownBy(() -> exchangeRateFacade.save(rateCreateDto))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("broker unavailable");

        verify(exchangeRateMapper).mapToEntity(rateCreateDto);
        verify(exchangeRateService).save(rate);
    }
}
