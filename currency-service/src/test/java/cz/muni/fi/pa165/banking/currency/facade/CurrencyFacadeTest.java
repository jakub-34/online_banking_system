package cz.muni.fi.pa165.banking.currency.facade;

import cz.muni.fi.pa165.banking.currency.api.CurrencyCreateDto;
import cz.muni.fi.pa165.banking.currency.api.CurrencyDto;
import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.integration.AuditClient;
import cz.muni.fi.pa165.banking.currency.mappers.CurrencyMapper;
import cz.muni.fi.pa165.banking.currency.service.CurrencyService;
import cz.muni.fi.pa165.banking.currency.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CurrencyFacadeTest {

    @Mock
    private CurrencyService currencyService;

    @Mock
    private CurrencyMapper currencyMapper;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private CurrencyFacade currencyFacade;

    private Currency currency;
    private CurrencyDto currencyDto;
    private CurrencyCreateDto currencyCreateDto;

    @BeforeEach
    void setUp() {
        currency = TestDataFactory.currencyCzk();
        currencyDto = TestDataFactory.currencyDtoCzk();
        currencyCreateDto = TestDataFactory.currencyCreateDtoCzk();
    }

    @Test
    void findById_ReturnsMappedDto() {
        when(currencyService.findById(1L)).thenReturn(currency);
        when(currencyMapper.mapToDto(currency)).thenReturn(currencyDto);

        CurrencyDto result = currencyFacade.findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo("CZK");
        verify(currencyService).findById(1L);
        verify(currencyMapper).mapToDto(currency);
    }

    @Test
    void findByCode_ReturnsMappedDto() {
        when(currencyService.findByCode("CZK")).thenReturn(currency);
        when(currencyMapper.mapToDto(currency)).thenReturn(currencyDto);

        CurrencyDto result = currencyFacade.findByCode("CZK");

        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo("CZK");
        verifyNoInteractions(auditClient);
    }

    @Test
    void findAll_ReturnsMappedList() {
        when(currencyService.findAll()).thenReturn(List.of(currency));
        when(currencyMapper.mapToDtoList(List.of(currency))).thenReturn(List.of(currencyDto));

        List<CurrencyDto> results = currencyFacade.findAll();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCode()).isEqualTo("CZK");
        verifyNoInteractions(auditClient);
    }

    @Test
    void create_MapsAndSavesAndReturnsDto() {
        when(currencyMapper.mapToEntity(currencyCreateDto)).thenReturn(currency);
        when(currencyService.create(currency)).thenReturn(currency);
        when(currencyMapper.mapToDto(currency)).thenReturn(currencyDto);

        CurrencyDto result = currencyFacade.create(currencyCreateDto);

        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo("CZK");
        verify(currencyMapper).mapToEntity(currencyCreateDto);
        verify(currencyService).create(currency);
        verify(auditClient).logAction(
                "CURRENCY",
                currency.getId(),
                "CURRENCY_CREATED",
                "currency-service",
                "code: CZK, name: Czech Koruna");
    }

    @Test
    void deleteById_CallsServiceAndPublishesAuditEvent() {
        when(currencyService.findById(1L)).thenReturn(currency);

        currencyFacade.deleteById(1L);

        verify(currencyService, times(1)).deleteById(1L);
        verify(auditClient).logAction(
                "CURRENCY",
                currency.getId(),
                "CURRENCY_DELETED",
                "currency-service",
                "code: CZK, name: Czech Koruna");
    }

    @Test
    void create_WhenAuditFails_PropagatesException() {
        when(currencyMapper.mapToEntity(currencyCreateDto)).thenReturn(currency);
        when(currencyService.create(currency)).thenReturn(currency);
        doThrow(new RuntimeException("broker unavailable")).when(auditClient).logAction(
                "CURRENCY",
                currency.getId(),
                "CURRENCY_CREATED",
                "currency-service",
                "code: CZK, name: Czech Koruna");

        assertThatThrownBy(() -> currencyFacade.create(currencyCreateDto))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("broker unavailable");

        verify(currencyMapper).mapToEntity(currencyCreateDto);
        verify(currencyService).create(currency);
    }
}
