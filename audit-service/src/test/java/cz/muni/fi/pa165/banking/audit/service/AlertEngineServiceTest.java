package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import cz.muni.fi.pa165.banking.audit.util.AuditConstants;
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
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 3, 0)); // Even though it's night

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
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 2, 30)); // 02:30 morning (suspicious)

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
        currentLog.setEntityType(AuditConstants.ENTITY_ACCOUNT);
        currentLog.setEntityId(200L);
        currentLog.setTimestamp(now);

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(200L, AuditConstants.ENTITY_ACCOUNT))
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

    @Test
    void evaluate_shouldIgnoreCurrencyEntityType() {
        AuditLog log = new AuditLog();
        log.setEntityType("CURRENCY");
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 3, 0)); // night hours, should still be ignored

        alertEngineService.evaluate(log);

        verify(alertServiceMock, never()).createAlert(any());
        verify(auditLogRepositoryMock, never()).findByEntityIdAndEntityType(any(), any());
    }

    @Test
    void evaluate_shouldNotTriggerNightTimeAlertDuringDayHours() {
        AuditLog log = new AuditLog();
        log.setEntityType(AuditConstants.ENTITY_ACCOUNT);
        log.setEntityId(10L);
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 12, 0)); // noon

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(10L, AuditConstants.ENTITY_ACCOUNT))
                .thenReturn(Collections.emptyList());

        alertEngineService.evaluate(log);

        verify(alertServiceMock, never()).createAlert(any());
    }

    @Test
    void evaluate_shouldTriggerNightTimeAlertAtBoundaryHour0() {
        AuditLog log = new AuditLog();
        log.setEntityType(AuditConstants.ENTITY_ACCOUNT);
        log.setEntityId(11L);
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 0, 0)); // midnight

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(11L, AuditConstants.ENTITY_ACCOUNT))
                .thenReturn(Collections.emptyList());

        alertEngineService.evaluate(log);

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertServiceMock, times(1)).createAlert(captor.capture());
        assertEquals(AlertSeverity.LOW, captor.getValue().getSeverity());
        assertEquals("NIGHT_TIME_ACTIVITY", captor.getValue().getRuleType());
    }

    @Test
    void evaluate_shouldTriggerNightTimeAlertAtBoundaryHour4() {
        AuditLog log = new AuditLog();
        log.setEntityType("TRANSACTION");
        log.setEntityId(12L);
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 4, 59)); // 04:59 - still in window

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(12L, "TRANSACTION"))
                .thenReturn(Collections.emptyList());

        alertEngineService.evaluate(log);

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertServiceMock, times(1)).createAlert(captor.capture());
        assertEquals(AlertSeverity.LOW, captor.getValue().getSeverity());
    }

    @Test
    void evaluate_shouldNotTriggerNightTimeAlertAtHour5() {
        AuditLog log = new AuditLog();
        log.setEntityType(AuditConstants.ENTITY_ACCOUNT);
        log.setEntityId(13L);
        log.setTimestamp(LocalDateTime.of(2026, 3, 21, 5, 0)); // 05:00 - boundary, NOT in window

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(13L, AuditConstants.ENTITY_ACCOUNT))
                .thenReturn(Collections.emptyList());

        alertEngineService.evaluate(log);

        verify(alertServiceMock, never()).createAlert(any());
    }

    @Test
    void evaluate_shouldTriggerBothAlertsWhenNightAndHighVelocity() {
        LocalDateTime nightTime = LocalDateTime.of(2026, 3, 21, 2, 0);

        AuditLog pastLog1 = new AuditLog(); pastLog1.setTimestamp(nightTime.minusSeconds(10));
        AuditLog pastLog2 = new AuditLog(); pastLog2.setTimestamp(nightTime.minusSeconds(20));
        AuditLog pastLog3 = new AuditLog(); pastLog3.setTimestamp(nightTime.minusSeconds(30));

        AuditLog currentLog = new AuditLog();
        currentLog.setEntityType("TRANSACTION");
        currentLog.setEntityId(14L);
        currentLog.setTimestamp(nightTime);

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(14L, "TRANSACTION"))
                .thenReturn(List.of(pastLog1, pastLog2, pastLog3));

        alertEngineService.evaluate(currentLog);

        // Both night-time and velocity alerts should be created
        verify(alertServiceMock, times(2)).createAlert(any());
    }

    @Test
    void evaluate_shouldNotTriggerVelocityWhenExactlyTwoRecentLogs() {
        LocalDateTime now = LocalDateTime.of(2026, 3, 21, 10, 0); // daytime, no night alert

        AuditLog pastLog1 = new AuditLog(); pastLog1.setTimestamp(now.minusSeconds(10));
        AuditLog pastLog2 = new AuditLog(); pastLog2.setTimestamp(now.minusSeconds(20));

        AuditLog currentLog = new AuditLog();
        currentLog.setEntityType(AuditConstants.ENTITY_ACCOUNT);
        currentLog.setEntityId(15L);
        currentLog.setTimestamp(now);

        when(auditLogRepositoryMock.findByEntityIdAndEntityType(15L, AuditConstants.ENTITY_ACCOUNT))
                .thenReturn(List.of(pastLog1, pastLog2));

        alertEngineService.evaluate(currentLog);

        // 2 recent logs in repo + current = below threshold of 3 in repo
        verify(alertServiceMock, never()).createAlert(any());
    }
}
