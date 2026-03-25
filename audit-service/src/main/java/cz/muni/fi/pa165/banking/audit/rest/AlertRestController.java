package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.facade.AlertFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/alerts")
@Tag(name = "Alerts", description = "Endpoints for viewing and resolving security and anomaly alerts")
public class AlertRestController {

    private final AlertFacade alertFacade;

    public AlertRestController(AlertFacade alertFacade) {
        this.alertFacade = alertFacade;
    }

    @GetMapping
	@Operation(summary = "Get all alerts", description = "Retrieves a list of all system alerts.")
    public ResponseEntity<List<AlertBasicViewDto>> getAllAlerts() {
        return ResponseEntity.ok(alertFacade.getAllAlerts());
    }

    @GetMapping("/status/{status}")
	@Operation(summary = "Get alerts by status", description = "Retrieves alerts filtered by their current status.")
    public ResponseEntity<List<AlertBasicViewDto>> getAlertsByStatus(@PathVariable AlertStatus status) {
        return ResponseEntity.ok(alertFacade.getAlertsByStatus(status));
    }

    @PutMapping("/{id}/resolve")
	@Operation(summary = "Resolve an alert", description = "Marks a specific alert as RESOLVED after it has been reviewed.")
    public ResponseEntity<AlertDetailedViewDto> resolveAlert(@PathVariable Long id) {
        return ResponseEntity.ok(alertFacade.resolveAlert(id));
    }
}