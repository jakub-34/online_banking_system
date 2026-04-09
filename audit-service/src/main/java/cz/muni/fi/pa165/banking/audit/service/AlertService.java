package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertService {
	
	private final AlertRepository alertRepository;

	public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    public Alert createAlert(Alert alert) {
        return alertRepository.save(alert);
    }

    public List<Alert> findAllAlerts() {
        return alertRepository.findAll();
    }

    public List<Alert> findAlertsByStatus(AlertStatus status) {
        return alertRepository.findByStatus(status);
    }

	public Alert resolveAlert(Long alertId) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert with ID " + alertId + " not found"));
        
        if (alert.getStatus() == AlertStatus.RESOLVED) {
            throw new IllegalStateException("Alert with ID " + alertId + " is already resolved.");
        }

        alert.setStatus(AlertStatus.RESOLVED);
        return alertRepository.save(alert);
    }
}
