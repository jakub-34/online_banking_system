package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.metrics.AuditMetricsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private AlertEngineService alertEngineService;

    @Mock
    private AuditMetricsService auditMetricsService;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void saveLog_shouldEvaluateAlertBeforeSaving() {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.TRANSACTION);
        log.setEntityId(1L);
        log.setTimestamp(LocalDateTime.now());

        when(auditLogRepository.save(log)).thenReturn(log);

        auditLogService.saveLog(log);

        // evaluate must be called before save
        var inOrder = inOrder(alertEngineService, auditLogRepository);
        inOrder.verify(alertEngineService).evaluate(log);
        inOrder.verify(auditLogRepository).save(log);
    }

    @Test
    void saveLog_shouldSaveAndReturnLog() {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(10L);

        AuditLog savedLog = new AuditLog();
        savedLog.setId(1L);
        savedLog.setEntityType(EntityType.ACCOUNT);
        savedLog.setEntityId(10L);

        when(auditLogRepository.save(log)).thenReturn(savedLog);

        AuditLog result = auditLogService.saveLog(log);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEntityType()).isEqualTo(EntityType.ACCOUNT); 
        verify(auditLogRepository).save(log);
    }

    @Test
    void findAllLogs_shouldReturnPagedLogs() {
        Pageable pageable = PageRequest.of(0, 50);

        AuditLog log1 = new AuditLog();
        log1.setId(1L);
        AuditLog log2 = new AuditLog();
        log2.setId(2L);
        Page<AuditLog> page = new PageImpl<>(List.of(log1, log2), pageable, 2);

        when(auditLogRepository.findAll(pageable)).thenReturn(page);

        Page<AuditLog> result = auditLogService.findAllLogs(pageable);

        assertThat(result.getContent()).containsExactly(log1, log2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        verify(auditLogRepository).findAll(pageable);
    }

    @Test
    void findAllLogs_shouldReturnEmptyPageWhenNoLogs() {
        Pageable pageable = PageRequest.of(0, 50);
        Page<AuditLog> page = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(auditLogRepository.findAll(pageable)).thenReturn(page);

        Page<AuditLog> result = auditLogService.findAllLogs(pageable);

        assertThat(result).isEmpty();
        verify(auditLogRepository).findAll(pageable);
    }

    @Test
    void findLogById_shouldReturnLogWhenFound() {
        AuditLog log = new AuditLog();
        log.setId(5L);
        log.setEntityType(EntityType.ACCOUNT);

        when(auditLogRepository.findById(5L)).thenReturn(Optional.of(log));

        AuditLog result = auditLogService.findLogById(5L);

        assertThat(result).isEqualTo(log);
        assertThat(result.getEntityType()).isEqualTo(EntityType.ACCOUNT); 
        verify(auditLogRepository).findById(5L);
    }

    @Test
    void findLogById_shouldThrowWhenLogNotFound() {
        when(auditLogRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> auditLogService.findLogById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(auditLogRepository).findById(99L);
    }

    @Test
    void findLogsByEntity_shouldReturnLogsForEntity() {
        AuditLog log1 = new AuditLog();
        log1.setId(1L);
        log1.setEntityId(42L);
        log1.setEntityType(EntityType.ACCOUNT);

        when(auditLogRepository.findByEntityIdAndEntityType(42L, EntityType.ACCOUNT)) 
                .thenReturn(List.of(log1));
        List<AuditLog> result = auditLogService.findLogsByEntity(42L, "ACCOUNT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEntityId()).isEqualTo(42L);
        verify(auditLogRepository).findByEntityIdAndEntityType(42L, EntityType.ACCOUNT);
    }
}
