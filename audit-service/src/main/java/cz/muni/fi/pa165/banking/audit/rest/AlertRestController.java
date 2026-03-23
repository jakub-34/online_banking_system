package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.facade.AlertFacade;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/alerts")
public class AlertRestController {

    private final AlertFacade alertFacade;

    public AlertRestController(AlertFacade alertFacade) {
        this.alertFacade = alertFacade;
    }

    @GetMapping
    public ResponseEntity<List<AlertBasicViewDto>> getAllAlerts() {
        return ResponseEntity.ok(alertFacade.getAllAlerts());
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<AlertBasicViewDto>> getAlertsByStatus(@PathVariable AlertStatus status) {
        return ResponseEntity.ok(alertFacade.getAlertsByStatus(status));
    }

    @PutMapping("/{id}/resolve")
    public ResponseEntity<AlertDetailedViewDto> resolveAlert(@PathVariable Long id) {
        return ResponseEntity.ok(alertFacade.resolveAlert(id));
    }
}