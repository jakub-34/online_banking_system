package cz.muni.fi.pa165.banking.audit.facade;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.mappers.AlertMapper;
import cz.muni.fi.pa165.banking.audit.service.AlertService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertFacade {
	
	private final AlertService alertService;
    private final AlertMapper alertMapper;

    public AlertFacade(AlertService alertService, AlertMapper alertMapper) {
        this.alertService = alertService;
        this.alertMapper = alertMapper;
    }

    public List<AlertBasicViewDto> getAllAlerts() {
        List<Alert> alerts = alertService.findAllAlerts();
        return alertMapper.mapToBasicDtoList(alerts);
    }

    public List<AlertBasicViewDto> getAlertsByStatus(AlertStatus status) {
        List<Alert> alerts = alertService.findAlertsByStatus(status);
        return alertMapper.mapToBasicDtoList(alerts);
    }

    public AlertDetailedViewDto resolveAlert(Long id) {
        Alert alert = alertService.resolveAlert(id);
        return alertMapper.mapToDetailedDto(alert);
    }
}
