package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.metrics.AuditMetricsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AuditMetricsService auditMetricsService;

    @InjectMocks
    private AlertService alertService;

    @Test
    void createAlert_shouldSaveAndReturnAlert() {
        Alert alert = new Alert();
        alert.setRuleType("NIGHT_TIME_ACTIVITY");
        alert.setSeverity(AlertSeverity.LOW);
        alert.setAccountId(1L);

        Alert savedAlert = new Alert();
        savedAlert.setId(1L);
        savedAlert.setRuleType("NIGHT_TIME_ACTIVITY");
        savedAlert.setSeverity(AlertSeverity.LOW);
        savedAlert.setAccountId(1L);

        when(alertRepository.save(alert)).thenReturn(savedAlert);

        Alert result = alertService.createAlert(alert);

        assertThat(result).isEqualTo(savedAlert);
        assertThat(result.getId()).isEqualTo(1L);
        verify(alertRepository).save(alert);
    }

    @Test
    void findAllAlerts_shouldReturnAllAlerts() {
        Alert alert1 = new Alert();
        alert1.setId(1L);
        Alert alert2 = new Alert();
        alert2.setId(2L);

        when(alertRepository.findAll()).thenReturn(List.of(alert1, alert2));

        List<Alert> result = alertService.findAllAlerts();

        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(alert1, alert2);
        verify(alertRepository).findAll();
    }

    @Test
    void findAllAlerts_shouldReturnEmptyListWhenNoAlerts() {
        when(alertRepository.findAll()).thenReturn(Collections.emptyList());

        List<Alert> result = alertService.findAllAlerts();

        assertThat(result).isEmpty();
        verify(alertRepository).findAll();
    }

    @Test
    void findAlertsByStatus_shouldReturnFilteredAlerts() {
        Alert openAlert = new Alert();
        openAlert.setId(1L);
        openAlert.setStatus(AlertStatus.OPEN);

        when(alertRepository.findByStatus(AlertStatus.OPEN)).thenReturn(List.of(openAlert));

        List<Alert> result = alertService.findAlertsByStatus(AlertStatus.OPEN);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AlertStatus.OPEN);
        verify(alertRepository).findByStatus(AlertStatus.OPEN);
    }

    @Test
    void resolveAlert_shouldSetStatusToResolvedAndSave() {
        Alert alert = new Alert();
        alert.setId(42L);
        alert.setStatus(AlertStatus.OPEN);

        Alert resolvedAlert = new Alert();
        resolvedAlert.setId(42L);
        resolvedAlert.setStatus(AlertStatus.RESOLVED);

        when(alertRepository.findById(42L)).thenReturn(Optional.of(alert));
        when(alertRepository.save(any(Alert.class))).thenReturn(resolvedAlert);

        Alert result = alertService.resolveAlert(42L);

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(result.getStatus()).isEqualTo(AlertStatus.RESOLVED);
    }

    @Test
    void resolveAlert_shouldThrowWhenAlertNotFound() {
        when(alertRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> alertService.resolveAlert(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(alertRepository, never()).save(any());
    }
}
