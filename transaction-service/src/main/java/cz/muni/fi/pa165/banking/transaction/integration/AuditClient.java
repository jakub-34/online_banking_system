package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

public interface AuditClient {

    @PostExchange("/audit-logs")
    void logAudit(@RequestBody AuditLogDto auditLog);
}
