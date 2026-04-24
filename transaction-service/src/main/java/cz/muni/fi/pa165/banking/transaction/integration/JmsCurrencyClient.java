package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.CurrencyOperationResponseDto;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Component
@ConditionalOnBean(JmsTemplate.class)
public class JmsCurrencyClient implements CurrencyClient {

    private final JmsTemplate jmsTemplate;
    private final ObjectMapper objectMapper;
    private final String queueName;

    public JmsCurrencyClient(JmsTemplate jmsTemplate,
                             ObjectMapper objectMapper,
                             @Value("${currency.queue.operations:currency.operations.queue}") String queueName) {
        this.jmsTemplate = jmsTemplate;
        this.objectMapper = objectMapper;
        this.queueName = queueName;
    }

    @Override
    public BigDecimal findExchangeRate(String from, String to) {
        String response = sendAndReceive("GET_EXCHANGE_RATE", from, to);
        CurrencyOperationResponseDto currencyResponse = readResponse(response);
        ensureSuccessfulResponse("GET_EXCHANGE_RATE", currencyResponse);
        return currencyResponse.getRate();
    }

    private CurrencyOperationResponseDto readResponse(String response) {
        try {
            return objectMapper.readValue(response, CurrencyOperationResponseDto.class);
        } catch (Exception e) {
            throw new IllegalStateException("Could not deserialize currency-service response", e);
        }
    }

    private void ensureSuccessfulResponse(String operation, CurrencyOperationResponseDto response) {
        if (response == null || !response.isSuccess()) {
            String errorMessage = response != null && response.getErrorMessage() != null
                    ? response.getErrorMessage()
                    : "Unknown currency-service error";
            throw new IllegalStateException("Currency JMS operation failed (" + operation + "): " + errorMessage);
        }
    }

    private String sendAndReceive(String operation, String fromCurrencyCode, String toCurrencyCode) {
        Map<String, Object> request = new HashMap<>();
        request.put("operation", operation);
        request.put("from_currency_code", fromCurrencyCode);
        request.put("to_currency_code", toCurrencyCode);

        try {
            String requestJson = objectMapper.writeValueAsString(request);
            Message response = jmsTemplate.sendAndReceive(queueName,
                    session -> session.createTextMessage(requestJson));

            if (response == null) {
                throw new IllegalStateException("No response from currency-service for operation: " + operation);
            }
            if (response instanceof TextMessage textMessage) {
                return textMessage.getText();
            }
            throw new IllegalStateException("Unsupported JMS response type from currency-service");
        } catch (Exception e) {
            throw new IllegalStateException("Currency JMS call failed for operation: " + operation, e);
        }
    }
}
