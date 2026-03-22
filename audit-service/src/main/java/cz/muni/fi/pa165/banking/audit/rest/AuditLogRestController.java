package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping(path = "/audit-logs")
public class AuditLogRestController {

    @PostMapping
    public ResponseEntity<AuditLogDetailedViewDto> createLog(
            @Valid @RequestBody AuditLogCreateDto dto) {
        
        AuditLogDetailedViewDto response = new AuditLogDetailedViewDto();
        response.setId(1L);
        response.setEntityType(dto.getEntityType());
        response.setEntityId(dto.getEntityId());
        response.setAction(dto.getAction());
        response.setPerformedBy(dto.getPerformedBy());
        response.setDetails(dto.getDetails());
        response.setTimestamp(LocalDateTime.now());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
