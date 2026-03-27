package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AuditClient {

    private final RestClient restClient;
    private final String auditServiceUrl;

    public AuditClient(RestClient restClient, @Value("${services.audit.url}") String auditServiceUrl) {
        this.restClient = restClient;
        this.auditServiceUrl = auditServiceUrl;
    }

    public void logAudit(AuditLogDto auditLog) {
        try {
            restClient.post()
                    .uri(auditServiceUrl + "/audit-logs")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(auditLog)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

