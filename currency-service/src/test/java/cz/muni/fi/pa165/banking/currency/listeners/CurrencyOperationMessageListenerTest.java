package cz.muni.fi.pa165.banking.currency.listeners;

import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.currency.integration.dto.CurrencyOperationResponse;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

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
        objectMapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        listener = new CurrencyOperationMessageListener(exchangeRateService, objectMapper);
    }

    @Test
    void getExchangeRateRequest_returnsRateResponse() throws Exception {
        ExchangeRate exchangeRate = new ExchangeRate();
        exchangeRate.setFromCurrency(new Currency("CZK", "Czech Koruna", "Kč"));
        exchangeRate.setToCurrency(new Currency("EUR", "Euro", "€"));
        exchangeRate.setRate(new BigDecimal("0.04"));

        when(exchangeRateService.findByFromAndTo("CZK", "EUR")).thenReturn(exchangeRate);

        String request = """
                {"operation": "GET_EXCHANGE_RATE", "from_currency_code": "CZK", "to_currency_code": "EUR"}
                """;

        String responseJson = listener.onMessage(request);
        CurrencyOperationResponse response = objectMapper.readValue(responseJson, CurrencyOperationResponse.class);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getOperation()).isEqualTo("GET_EXCHANGE_RATE");
        assertThat(response.getFromCurrencyCode()).isEqualTo("CZK");
        assertThat(response.getToCurrencyCode()).isEqualTo("EUR");
        assertThat(response.getRate()).isEqualByComparingTo(new BigDecimal("0.04"));
        assertThat(response.getErrorMessage()).isNull();
    }

    @Test
    void convertAmountRequest_returnsConvertedAmountResponse() throws Exception {
        when(exchangeRateService.convert("CZK", "EUR", new BigDecimal("1000.00")))
                .thenReturn(new BigDecimal("40.00"));

        String request = """
                {"operation": "CONVERT_AMOUNT", "from_currency_code": "CZK", "to_currency_code": "EUR", "amount": 1000.00}
                """;

        String responseJson = listener.onMessage(request);
        CurrencyOperationResponse response = objectMapper.readValue(responseJson, CurrencyOperationResponse.class);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getOperation()).isEqualTo("CONVERT_AMOUNT");
        assertThat(response.getConvertedAmount()).isEqualByComparingTo(new BigDecimal("40.00"));
        assertThat(response.getErrorMessage()).isNull();
    }

    @Test
    void exchangeRateNotFound_returnsErrorResponse() throws Exception {
        when(exchangeRateService.findByFromAndTo("CZK", "USD"))
                .thenThrow(new ResourceNotFoundException("Exchange rate not found for CZK->USD"));

        String request = """
                {"operation": "GET_EXCHANGE_RATE", "from_currency_code": "CZK", "to_currency_code": "USD"}
                """;

        String responseJson = listener.onMessage(request);
        CurrencyOperationResponse response = objectMapper.readValue(responseJson, CurrencyOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Exchange rate not found for CZK->USD");
    }

    @Test
    void unsupportedOperation_returnsErrorResponse() throws Exception {
        String request = """
                {"operation": "UNKNOWN", "from_currency_code": "CZK", "to_currency_code": "EUR"}
                """;

        String responseJson = listener.onMessage(request);
        CurrencyOperationResponse response = objectMapper.readValue(responseJson, CurrencyOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Unsupported currency operation");
    }

    @Test
    void malformedJson_returnsErrorResponse() throws Exception {
        String responseJson = listener.onMessage("not valid json");
        CurrencyOperationResponse response = objectMapper.readValue(responseJson, CurrencyOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Internal error");
    }
}
