package cz.muni.fi.pa165.banking.transaction.integration;

import jakarta.jms.TextMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JmsCurrencyClientTest {

    @Mock
    private JmsTemplate jmsTemplate;

    private JmsCurrencyClient client;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        client = new JmsCurrencyClient(jmsTemplate, objectMapper, "currency.operations.queue");
    }

    @Test
    void findExchangeRate_success_returnsRate() throws Exception {
        TextMessage responseMessage = mock(TextMessage.class);
        when(responseMessage.getText()).thenReturn("""
                {
                  "success": true,
                  "operation": "GET_EXCHANGE_RATE",
                  "from_currency_code": "CZK",
                  "to_currency_code": "EUR",
                  "rate": 0.04
                }
                """);
        when(jmsTemplate.sendAndReceive(eq("currency.operations.queue"), any())).thenReturn(responseMessage);

        BigDecimal rate = client.findExchangeRate("CZK", "EUR");

        assertEquals(0, new BigDecimal("0.04").compareTo(rate));
    }

    @Test
    void getExchangeRate_sameCurrency_skipsJmsAndReturnsOne() {
        BigDecimal rate = client.getExchangeRate("CZK", "CZK");

        assertEquals(0, BigDecimal.ONE.compareTo(rate));
    }

    @Test
    void findExchangeRate_errorResponse_throwsWithRemoteReason() throws Exception {
        TextMessage responseMessage = mock(TextMessage.class);
        when(responseMessage.getText()).thenReturn("""
                {
                  "success": false,
                  "error_message": "Exchange rate not found for: CZK -> XYZ"
                }
                """);
        when(jmsTemplate.sendAndReceive(eq("currency.operations.queue"), any())).thenReturn(responseMessage);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> client.findExchangeRate("CZK", "XYZ"));

        assertTrue(ex.getMessage().contains("Exchange rate not found"));
    }

    @Test
    void findExchangeRate_noResponse_throws() {
        when(jmsTemplate.sendAndReceive(eq("currency.operations.queue"), any())).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> client.findExchangeRate("CZK", "EUR"));

        assertTrue(ex.getMessage().contains("No response from currency-service"));
    }
}
