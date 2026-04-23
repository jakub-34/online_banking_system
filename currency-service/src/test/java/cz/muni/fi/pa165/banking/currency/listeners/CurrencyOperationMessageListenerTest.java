package cz.muni.fi.pa165.banking.currency.listeners;

import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationRequest;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrencyOperationMessageListenerTest {

    @Mock
    private ExchangeRateService exchangeRateService;

    private ObjectMapper objectMapper;
    private CurrencyOperationMessageListener listener;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        listener = new CurrencyOperationMessageListener(exchangeRateService, objectMapper);
    }

    @Test
    void getExchangeRateRequest_returnsRateResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("GET_EXCHANGE_RATE");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("EUR");

        ExchangeRate exchangeRate = new ExchangeRate();
        exchangeRate.setFromCurrencyCode("CZK");
        exchangeRate.setToCurrencyCode("EUR");
        exchangeRate.setRate(new BigDecimal("0.04"));

        when(exchangeRateService.findByFromAndTo("CZK", "EUR")).thenReturn(exchangeRate);

        String response = listener.onMessage(objectMapper.writeValueAsString(request));

        assertThat(response).contains("\"operation\":\"GET_EXCHANGE_RATE\"");
        assertThat(response).contains("\"fromCurrencyCode\":\"CZK\"");
        assertThat(response).contains("\"toCurrencyCode\":\"EUR\"");
        assertThat(response).contains("\"rate\":0.04");
        assertThat(response).contains("\"success\":true");
    }

    @Test
    void convertAmountRequest_returnsConvertedAmountResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("CONVERT_AMOUNT");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("EUR");
        request.setAmount(new BigDecimal("1000.00"));

        when(exchangeRateService.convert("CZK", "EUR", new BigDecimal("1000.00")))
                .thenReturn(new BigDecimal("40.00"));

        String response = listener.onMessage(objectMapper.writeValueAsString(request));

        assertThat(response).contains("\"operation\":\"CONVERT_AMOUNT\"");
        assertThat(response).contains("\"convertedAmount\":40.00");
        assertThat(response).contains("\"success\":true");
    }

    @Test
    void unsupportedOperation_returnsErrorResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("UNKNOWN");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("EUR");

        String response = listener.onMessage(objectMapper.writeValueAsString(request));

        assertThat(response).contains("\"success\":false");
        assertThat(response).contains("Unsupported currency operation");
    }

    @Test
    void exchangeRateNotFound_returnsErrorResponse() throws Exception {
        CurrencyOperationRequest request = new CurrencyOperationRequest();
        request.setOperation("GET_EXCHANGE_RATE");
        request.setFromCurrencyCode("CZK");
        request.setToCurrencyCode("USD");

        when(exchangeRateService.findByFromAndTo("CZK", "USD"))
                .thenThrow(new ResourceNotFoundException("Exchange rate not found"));

        String response = listener.onMessage(objectMapper.writeValueAsString(request));

        assertThat(response).contains("\"success\":false");
        assertThat(response).contains("Exchange rate not found");
    }
}
