package cz.muni.fi.pa165.banking.account.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

@Component
public class AuditClient {

    private final RestClient restClient;
    private final String auditServiceUrl;

    public AuditClient(RestClient restClient,
                       @Value("${services.audit.url:http://localhost:8084/api/v1}") String auditServiceUrl) {
        this.restClient = restClient;
        this.auditServiceUrl = auditServiceUrl;
    }

    public void logAction(String entityType, Long entityId, String action, String performedBy, String details) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("entity_type", entityType);
            body.put("entity_id", entityId);
            body.put("action", action);
            body.put("performed_by", performedBy);
            if (details != null) {
                body.put("details", details);
            }

            restClient.post()
                    .uri(auditServiceUrl + "/audit-logs")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            // Audit failure must not break account operations
        }
    }
}
