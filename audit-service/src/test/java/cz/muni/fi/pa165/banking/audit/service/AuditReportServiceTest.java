package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import tools.jackson.databind.ObjectMapper;
import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditReportServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditReportService auditReportService;

    @BeforeEach
    void setUp() {
        auditReportService = new AuditReportService(auditLogRepository, new ObjectMapper());
    }

    private AuditLog accountLog(Long entityId, String action, LocalDateTime timestamp) {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setTimestamp(timestamp);
        return log;
    }

    private AuditLog transactionLog(Long entityId, String action, LocalDateTime timestamp, String detailsJson) {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.TRANSACTION);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setTimestamp(timestamp);
        log.setDetails(detailsJson);
        return log;
    }

    @Test
    void generateReport_shouldReturnEmptyReportWhenNoLogs() {
        when(auditLogRepository.findAll()).thenReturn(Collections.emptyList());

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getActionCounts()).isEmpty();
        assertThat(report.getPeakUsageHours()).isEmpty();
        assertThat(report.getMostActiveAccounts()).isEmpty();
        assertThat(report.getTotalVolumesByCurrency()).isEmpty();
    }

    @Test
    void generateReport_shouldCountActionsByType() {
        LocalDateTime now = LocalDateTime.now();
        List<AuditLog> logs = List.of(
                accountLog(1L, "CREATE", now),
                accountLog(2L, "CREATE", now),
                accountLog(3L, "UPDATE", now)
        );
        when(auditLogRepository.findAll()).thenReturn(logs);

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getActionCounts()).containsEntry("CREATE", 2L);
        assertThat(report.getActionCounts()).containsEntry("UPDATE", 1L);
    }

    @Test
    void generateReport_shouldGroupByPeakHour() {
        List<AuditLog> logs = List.of(
                accountLog(1L, "CREATE", LocalDateTime.of(2026, 1, 1, 9, 0)),
                accountLog(2L, "CREATE", LocalDateTime.of(2026, 1, 1, 9, 30)),
                accountLog(3L, "UPDATE", LocalDateTime.of(2026, 1, 1, 14, 0))
        );
        when(auditLogRepository.findAll()).thenReturn(logs);

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getPeakUsageHours()).containsEntry(9, 2L);
        assertThat(report.getPeakUsageHours()).containsEntry(14, 1L);
    }

    @Test
    void generateReport_shouldCountMostActiveAccounts() {
        LocalDateTime now = LocalDateTime.now();
        List<AuditLog> logs = List.of(
                accountLog(1L, "CREATE", now),
                accountLog(1L, "UPDATE", now),
                accountLog(2L, "CREATE", now)
        );
        when(auditLogRepository.findAll()).thenReturn(logs);

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getMostActiveAccounts()).containsEntry(1L, 2L);
        assertThat(report.getMostActiveAccounts()).containsEntry(2L, 1L);
    }

    @Test
    void generateReport_shouldCalculateVolumesByCurrency() {
        LocalDateTime now = LocalDateTime.now();
        List<AuditLog> logs = List.of(
                transactionLog(1L, "TRANSFER", now, "{\"amount\":\"100.00\",\"currency\":\"CZK\",\"sourceAccountId\":1,\"destinationAccountId\":2}"),
                transactionLog(2L, "TRANSFER", now, "{\"amount\":\"50.50\",\"currency\":\"CZK\",\"sourceAccountId\":3,\"destinationAccountId\":4}"),
                transactionLog(3L, "TRANSFER", now, "{\"amount\":\"200.00\",\"currency\":\"EUR\",\"sourceAccountId\":1,\"destinationAccountId\":5}")
        );
        when(auditLogRepository.findAll()).thenReturn(logs);

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getTotalVolumesByCurrency()).containsEntry("CZK", new BigDecimal("150.50"));
        assertThat(report.getTotalVolumesByCurrency()).containsEntry("EUR", new BigDecimal("200.00"));
    }

    @Test
    void generateReport_shouldFilterByDays() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog recentLog = accountLog(1L, "CREATE", now.minusDays(1));
        AuditLog oldLog = accountLog(2L, "UPDATE", now.minusDays(10));

        when(auditLogRepository.findAll()).thenReturn(List.of(recentLog, oldLog));

        AuditReportDto report = auditReportService.generateReport(7, null);

        assertThat(report.getActionCounts()).containsEntry("CREATE", 1L);
        assertThat(report.getActionCounts()).doesNotContainKey("UPDATE");
    }

    @Test
    void generateReport_shouldIncludeAllLogsWhenDaysIsNull() {
        LocalDateTime now = LocalDateTime.now();
        List<AuditLog> logs = List.of(
                accountLog(1L, "CREATE", now.minusYears(5)),
                accountLog(2L, "UPDATE", now.minusDays(1))
        );
        when(auditLogRepository.findAll()).thenReturn(logs);

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getActionCounts()).containsEntry("CREATE", 1L);
        assertThat(report.getActionCounts()).containsEntry("UPDATE", 1L);
    }

    @Test
    void generateReport_withAccountId_shouldFilterDirectAccountLogs() {
        LocalDateTime now = LocalDateTime.now();
        List<AuditLog> logs = List.of(
                accountLog(1L, "CREATE", now),
                accountLog(2L, "UPDATE", now) // different account
        );
        when(auditLogRepository.findAll()).thenReturn(logs);

        AuditReportDto report = auditReportService.generateReport(null, 1L);

        assertThat(report.getMostActiveAccounts()).containsEntry(1L, 1L);
        assertThat(report.getMostActiveAccounts()).doesNotContainKey(2L);
    }

    @Test
    void generateReport_withAccountId_shouldFilterBySourceAccountInTransaction() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog txLog = transactionLog(1L, "TRANSFER", now,
                "{\"amount\":\"500.00\",\"currency\":\"CZK\",\"sourceAccountId\":10,\"destinationAccountId\":20}");

        when(auditLogRepository.findAll()).thenReturn(List.of(txLog));

        AuditReportDto report = auditReportService.generateReport(null, 10L);

        assertThat(report.getTotalVolumesByCurrency()).containsEntry("CZK", new BigDecimal("500.00"));
    }

    @Test
    void generateReport_withAccountId_shouldFilterByDestinationAccountInTransaction() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog txLog = transactionLog(1L, "TRANSFER", now,
                "{\"amount\":\"300.00\",\"currency\":\"EUR\",\"sourceAccountId\":10,\"destinationAccountId\":20}");

        when(auditLogRepository.findAll()).thenReturn(List.of(txLog));

        AuditReportDto report = auditReportService.generateReport(null, 20L);

        assertThat(report.getTotalVolumesByCurrency()).containsEntry("EUR", new BigDecimal("300.00"));
    }

    @Test
    void generateReport_withAccountId_shouldExcludeUnrelatedTransactions() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog txLog = transactionLog(1L, "TRANSFER", now,
                "{\"amount\":\"999.00\",\"currency\":\"USD\",\"sourceAccountId\":5,\"destinationAccountId\":6}");

        when(auditLogRepository.findAll()).thenReturn(List.of(txLog));

        AuditReportDto report = auditReportService.generateReport(null, 99L);

        assertThat(report.getTotalVolumesByCurrency()).isEmpty();
    }

    @Test
    void generateReport_shouldSkipTransactionsWithInvalidJson() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog invalidLog = transactionLog(1L, "TRANSFER", now, "not-valid-json");

        when(auditLogRepository.findAll()).thenReturn(List.of(invalidLog));

        // Should not throw — invalid JSON is silently skipped
        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getTotalVolumesByCurrency()).isEmpty();
    }

    @Test
    void generateReport_shouldSkipTransactionsWithMissingAmountOrCurrency() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog missingAmount = transactionLog(1L, "TRANSFER", now, "{\"currency\":\"CZK\"}");
        AuditLog missingCurrency = transactionLog(2L, "TRANSFER", now, "{\"amount\":\"100.00\"}");

        when(auditLogRepository.findAll()).thenReturn(List.of(missingAmount, missingCurrency));

        AuditReportDto report = auditReportService.generateReport(null, null);

        assertThat(report.getTotalVolumesByCurrency()).isEmpty();
    }
}
