package cz.muni.fi.pa165.banking.currency.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

@Component
public class AuditClient {

    private static final Logger log = LoggerFactory.getLogger(AuditClient.class);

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
        try {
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
            log.info("Sent audit log message to queue '{}': {}", queueName, json);
        } catch (Exception e) {
            log.warn("Failed to send audit log message: {}", e.getMessage(), e);
        }
    }
}
