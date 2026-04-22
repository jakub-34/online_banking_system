package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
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
class JmsAccountClientTest {

    @Mock
    private JmsTemplate jmsTemplate;

    private JmsAccountClient client;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        client = new JmsAccountClient(jmsTemplate, objectMapper, "account.operations.queue");
    }

    @Test
    void getAccount_success_mapsWrappedResponse() throws Exception {
        TextMessage responseMessage = mock(TextMessage.class);
        when(responseMessage.getText()).thenReturn("""
                {
                  "success": true,
                  "account_id": 10,
                  "status": "ACTIVE",
                  "currency_code": "CZK",
                  "balance": 250.00
                }
                """);
        when(jmsTemplate.sendAndReceive(eq("account.operations.queue"), any())).thenReturn(responseMessage);

        AccountDto result = client.getAccount(10L);

        assertEquals(10L, result.getId());
        assertEquals("ACTIVE", result.getStatus());
        assertEquals("CZK", result.getCurrencyCode());
        assertEquals(0, new BigDecimal("250.00").compareTo(result.getBalance()));
    }

    @Test
    void credit_errorResponse_throwsWithRemoteReason() throws Exception {
        TextMessage responseMessage = mock(TextMessage.class);
        when(responseMessage.getText()).thenReturn("""
                {
                  "success": false,
                  "error_message": "Insufficient funds"
                }
                """);
        when(jmsTemplate.sendAndReceive(eq("account.operations.queue"), any())).thenReturn(responseMessage);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> client.credit(15L, new BigDecimal("500.00")));

        assertTrue(ex.getMessage().contains("Insufficient funds"));
    }

    @Test
    void debit_noResponse_throws() {
        when(jmsTemplate.sendAndReceive(eq("account.operations.queue"), any())).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> client.debit(5L, new BigDecimal("10.00")));

        assertTrue(ex.getMessage().contains("Account JMS call failed"));
    }
}



