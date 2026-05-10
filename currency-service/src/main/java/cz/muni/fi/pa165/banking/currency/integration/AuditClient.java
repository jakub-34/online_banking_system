package cz.muni.fi.pa165.banking.currency.integration;

import cz.muni.fi.pa165.banking.currency.integration.dto.AuditLogMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class AuditClient {

    private final JmsTemplate jmsTemplate;
    private final ObjectMapper objectMapper;
    private final String queueName;

    public AuditClient(JmsTemplate jmsTemplate,
                       ObjectMapper objectMapper,
                       @Value("${audit.queue.name}") String queueName) {
        this.jmsTemplate = jmsTemplate;
        this.objectMapper = objectMapper;
        this.queueName = queueName;
    }

    public void logAction(String entityType, Long entityId, String action,
                          String performedBy, String details) {
        AuditLogMessage message = new AuditLogMessage(entityType, entityId, action, performedBy, details);
        String json = objectMapper.writeValueAsString(message);
        jmsTemplate.convertAndSend(queueName, json);
    }
}
