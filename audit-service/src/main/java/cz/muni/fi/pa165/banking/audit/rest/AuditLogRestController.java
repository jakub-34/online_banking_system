package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.facade.AuditLogFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@RestController
@RequestMapping(path = "/audit-logs")
@Tag(name = "Audit Logs", description = "Endpoints for managing and retrieving system audit logs")
public class AuditLogRestController {

    private final AuditLogFacade auditLogFacade;

    public AuditLogRestController(AuditLogFacade auditLogFacade) {
        this.auditLogFacade = auditLogFacade;
    }

    @PostMapping
    @Operation(summary = "Create a new audit log", description = "Used by other microservices to log significant actions (e.g., transactions, account creation).")
    public ResponseEntity<AuditLogDetailedViewDto> createLog(@Valid @RequestBody AuditLogCreateDto dto) {
        AuditLogDetailedViewDto response = auditLogFacade.createAuditLog(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Get audit logs", description = "Retrieves a paginated list of recorded audit logs.")
    public ResponseEntity<Page<AuditLogBasicViewDto>> getAllLogs(Pageable pageable) {
        return ResponseEntity.ok(auditLogFacade.getAllLogs(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get audit log details", description = "Retrieves detailed information about a specific audit log by its ID.")
    public ResponseEntity<AuditLogDetailedViewDto> getLogById(@PathVariable Long id) {
        return ResponseEntity.ok(auditLogFacade.getLogById(id));
    }

    @GetMapping("/entity/{entityType}/{entityId}")
    @Operation(summary = "Get logs by entity", description = "Retrieves all audit logs related to a specific entity.")
    public ResponseEntity<List<AuditLogBasicViewDto>> getLogsByEntity(
            @PathVariable String entityType, 
            @PathVariable Long entityId) {
        return ResponseEntity.ok(auditLogFacade.getLogsByEntity(entityId, entityType));
    }
}