package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AlertEngineServiceTest {
	
	private AlertService alertServiceMock;
    private AuditLogRepository auditLogRepositoryMock;
    private AlertEngineService alertEngineService;

	@BeforeEach
    void setUp() {
        alertServiceMock = mock(AlertService.class);
        auditLogRepositoryMock = mock(AuditLogRepository.class);
        
        alertEngineService = new AlertEngineService(alertServiceMock, auditLogRepositoryMock);
    }

	@Test
    void evaluate_shouldIgnoreUnknownEntityTypes() {
        // Arrange
        AuditLog log = new AuditLog();
        log.setEntityType("UNKNOWN_TYPE");
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 3, 0)); // I když je to v noci

        // Act
        alertEngineService.evaluate(log);

        // Assert
        verify(alertServiceMock, never()).createAlert(any());
        verify(auditLogRepositoryMock, never()).findByEntityIdAndEntityType(any(), any());
    }

	@Test
    void evaluate_shouldTriggerNightTimeAlert() {
        // Arrange
        AuditLog log = new AuditLog();
        log.setEntityType("TRANSACTION");
        log.setEntityId(100L);
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 2, 30)); // 02:30 ráno (podezřelé)

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(100L, "TRANSACTION"))
                .thenReturn(Collections.emptyList());

        // Act
        alertEngineService.evaluate(log);

        // Assert
        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(alertServiceMock, times(1)).createAlert(alertCaptor.capture());
        
        Alert capturedAlert = alertCaptor.getValue();
        assertEquals(AlertSeverity.LOW, capturedAlert.getSeverity());
        assertEquals("NIGHT_TIME_ACTIVITY", capturedAlert.getRuleType());
        assertEquals(100L, capturedAlert.getAccountId());
    }

	@Test
    void evaluate_shouldTriggerVelocityAlertWhenTooManyTransactions() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();
        
        // 3 incomming transactions in the last minute
        AuditLog pastLog1 = new AuditLog(); pastLog1.setTimestamp(now.minusSeconds(10));
        AuditLog pastLog2 = new AuditLog(); pastLog2.setTimestamp(now.minusSeconds(20));
        AuditLog pastLog3 = new AuditLog(); pastLog3.setTimestamp(now.minusSeconds(30));

        AuditLog currentLog = new AuditLog();
        currentLog.setEntityType("BANK_ACCOUNT");
        currentLog.setEntityId(200L);
        currentLog.setTimestamp(now);

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(200L, "BANK_ACCOUNT"))
                .thenReturn(List.of(pastLog1, pastLog2, pastLog3));

        // Act
        alertEngineService.evaluate(currentLog);

        // Assert
        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(alertServiceMock, times(1)).createAlert(alertCaptor.capture());
        
        Alert capturedAlert = alertCaptor.getValue();
        assertEquals(AlertSeverity.HIGH, capturedAlert.getSeverity());
        assertEquals("HIGH_VELOCITY_ACTIVITY", capturedAlert.getRuleType());
    }

	@Test
    void evaluate_shouldNotTriggerVelocityAlertWhenTransactionsAreOld() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();
        
        // 3 transactions, but older than 1 minute
        AuditLog pastLog1 = new AuditLog(); pastLog1.setTimestamp(now.minusHours(1));
        AuditLog pastLog2 = new AuditLog(); pastLog2.setTimestamp(now.minusHours(2));
        AuditLog pastLog3 = new AuditLog(); pastLog3.setTimestamp(now.minusHours(3));

        AuditLog currentLog = new AuditLog();
        currentLog.setEntityType("TRANSACTION");
        currentLog.setEntityId(300L);
        currentLog.setTimestamp(now);

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(300L, "TRANSACTION"))
                .thenReturn(List.of(pastLog1, pastLog2, pastLog3));

        // Act
        alertEngineService.evaluate(currentLog);

        // Assert
        verify(alertServiceMock, never()).createAlert(any());
    }
}
