package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.metrics.AuditMetricsService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertService {
	
	private final AlertRepository alertRepository;
    private final AuditMetricsService auditMetricsService;

	public AlertService(AlertRepository alertRepository, AuditMetricsService auditMetricsService) {
        this.alertRepository = alertRepository;
        this.auditMetricsService = auditMetricsService;
    }

    public Alert createAlert(Alert alert) {
        Alert savedAlert = alertRepository.save(alert);
        auditMetricsService.alertCreated();
        return savedAlert;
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
