package cz.muni.fi.pa165.banking.currency.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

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

    @Transactional
    public void logAction(String entityType, Long entityId, String action,
                          String performedBy, String details) {
        Map<String, Object> body = new HashMap<>();
        body.put("entity_type", entityType);
        body.put("entity_id", entityId);
        body.put("action", action);
        body.put("performed_by", performedBy);
        if (details != null) {
            body.put("details", details);
        }

        String json = objectMapper.writeValueAsString(body);
        jmsTemplate.convertAndSend(queueName, json);
    }
}
