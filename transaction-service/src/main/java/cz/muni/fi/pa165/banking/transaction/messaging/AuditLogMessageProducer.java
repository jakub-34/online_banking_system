package cz.muni.fi.pa165.banking.transaction.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMessageProducer {

    private final JmsTemplate jmsTemplate;
    private final ObjectMapper objectMapper;
    private final String queueName;

    public AuditLogMessageProducer(JmsTemplate jmsTemplate,
                                   ObjectMapper objectMapper,
                                   @Value("${audit.queue.name}") String queueName) {
        this.jmsTemplate = jmsTemplate;
        this.objectMapper = objectMapper;
        this.queueName = queueName;
    }

    public void sendAuditLog(AuditLogDto auditLogDto) {
        try {
            String messageJson = objectMapper.writeValueAsString(auditLogDto);
            jmsTemplate.convertAndSend(queueName, messageJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize audit log message", e);
        }
    }
}

