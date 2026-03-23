package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.facade.AuditLogFacade;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/audit-logs")
public class AuditLogRestController {

    private final AuditLogFacade auditLogFacade;

    public AuditLogRestController(AuditLogFacade auditLogFacade) {
        this.auditLogFacade = auditLogFacade;
    }

    @PostMapping
    public ResponseEntity<AuditLogDetailedViewDto> createLog(@Valid @RequestBody AuditLogCreateDto dto) {
        AuditLogDetailedViewDto response = auditLogFacade.createAuditLog(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AuditLogBasicViewDto>> getAllLogs() {
        return ResponseEntity.ok(auditLogFacade.getAllLogs());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditLogDetailedViewDto> getLogById(@PathVariable Long id) {
        return ResponseEntity.ok(auditLogFacade.getLogById(id));
    }

    @GetMapping("/entity/{entityType}/{entityId}")
    public ResponseEntity<List<AuditLogBasicViewDto>> getLogsByEntity(
            @PathVariable String entityType, 
            @PathVariable Long entityId) {
        return ResponseEntity.ok(auditLogFacade.getLogsByEntity(entityId, entityType));
    }
}