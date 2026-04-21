package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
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
public class JmsAccountClient implements AccountClient {

    private final JmsTemplate jmsTemplate;
    private final ObjectMapper objectMapper;
    private final String queueName;

    public JmsAccountClient(JmsTemplate jmsTemplate,
                            ObjectMapper objectMapper,
                            @Value("${account.queue.name:account.operations.queue}") String queueName) {
        this.jmsTemplate = jmsTemplate;
        this.objectMapper = objectMapper;
        this.queueName = queueName;
    }

    @Override
    public AccountDto getAccount(Long id) {
        String response = sendAndReceive("GET_ACCOUNT", id, null);
        try {
            return objectMapper.readValue(response, AccountDto.class);
        } catch (Exception e) {
            throw new IllegalStateException("Could not deserialize account-service response", e);
        }
    }

    @Override
    public void credit(Long id, BigDecimal amount) {
        sendAndReceive("CREDIT", id, amount);
    }

    @Override
    public void debit(Long id, BigDecimal amount) {
        sendAndReceive("DEBIT", id, amount);
    }

    private String sendAndReceive(String operation, Long accountId, BigDecimal amount) {
        Map<String, Object> request = new HashMap<>();
        request.put("operation", operation);
        request.put("accountId", accountId);
        if (amount != null) {
            request.put("amount", amount);
        }

        try {
            String requestJson = objectMapper.writeValueAsString(request);
            Message response = jmsTemplate.sendAndReceive(queueName,
                    session -> session.createTextMessage(requestJson));

            if (response == null) {
                throw new IllegalStateException("No response from account-service for operation: " + operation);
            }
            if (response instanceof TextMessage textMessage) {
                return textMessage.getText();
            }
            throw new IllegalStateException("Unsupported JMS response type from account-service");
        } catch (Exception e) {
            throw new IllegalStateException("Account JMS call failed for operation: " + operation, e);
        }
    }
}



