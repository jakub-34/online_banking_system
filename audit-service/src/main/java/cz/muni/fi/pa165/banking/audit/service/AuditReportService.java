package cz.muni.fi.pa165.banking.audit.service;

import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import cz.muni.fi.pa165.banking.audit.util.AuditConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AuditReportService {

    private static final Logger log = LoggerFactory.getLogger(AuditReportService.class);

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditReportService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    public AuditReportDto generateReport(Integer days, Long accountId) {

        // 1. Fetch all logs
        List<AuditLog> allLogs = auditLogRepository.findAll();

        // 2. Filter by time and optionally by accountId
        LocalDateTime cutoffDate = (days != null) ? LocalDateTime.now().minusDays(days) : LocalDateTime.MIN;

        List<AuditLog> filteredLogs = allLogs.stream()
                .filter(log -> log.getTimestamp().isAfter(cutoffDate))
                .filter(log -> filterByAccount(log, accountId))
                .toList();

        // 3. Populate DTO using Java Streams
        AuditReportDto report = new AuditReportDto();

        // Count actions by type
        report.setActionCounts(filteredLogs.stream()
                .collect(Collectors.groupingBy(AuditLog::getAction, Collectors.counting())));

        // Group by hour to find peak usage
        report.setPeakUsageHours(filteredLogs.stream()
                .collect(Collectors.groupingBy(log -> log.getTimestamp().getHour(), Collectors.counting())));

        // Count activities per account
        report.setMostActiveAccounts(filteredLogs.stream()
                .filter(logItem -> AuditConstants.ENTITY_ACCOUNT.equals(logItem.getEntityType())) // ZMĚNĚNO NA KONSTANTU
                .collect(Collectors.groupingBy(AuditLog::getEntityId, Collectors.counting())));

        // 4. Calculate total transaction volumes from JSON details
        report.setTotalVolumesByCurrency(calculateVolumes(filteredLogs));

        return report;
    }

    private boolean filterByAccount(AuditLog auditLog, Long accountId) {

        // Global report
        if (accountId == null) {
            return true;
        }

        // Direct account action
        if (AuditConstants.ENTITY_ACCOUNT.equals(auditLog.getEntityType())) {
            return accountId.equals(auditLog.getEntityId());
        }

        // Transaction action
        if (AuditConstants.ENTITY_TRANSACTION.equals(auditLog.getEntityType()) && auditLog.getDetails() != null) {
            try {
                JsonNode json = objectMapper.readTree(auditLog.getDetails());

                // Check if the account was either the sender or the receiver
                boolean isSource = json.has("sourceAccountId") && json.get("sourceAccountId").asLong() == accountId;
                boolean isDest = json.has("destinationAccountId") && json.get("destinationAccountId").asLong() == accountId;

                return isSource || isDest;
            } catch (Exception e) {
                log.warn("Failed to parse transaction details for log ID {}: {}", auditLog.getId(), e.getMessage());
                return false;
            }
        }

        return false;
    }

    private Map<String, BigDecimal> calculateVolumes(List<AuditLog> logs) {
        Map<String, BigDecimal> volumes = new HashMap<>();

        for (AuditLog auditLog : logs) {
            if (AuditConstants.ENTITY_TRANSACTION.equals(auditLog.getEntityType()) && auditLog.getDetails() != null) {
                try {
                    // Parse details as JSON tree
                    JsonNode json = objectMapper.readTree(auditLog.getDetails());

                    if (json.has("amount") && json.has("currency")) {
                        BigDecimal amount = new BigDecimal(json.get("amount").asText());
                        String currency = json.get("currency").asText();

                        // Accumulate amounts by currency
                        volumes.merge(currency, amount, BigDecimal::add);
                    }
                } catch (Exception e) {
                    log.warn("Failed to calculate volume for log ID {}: {}", auditLog.getId(), e.getMessage());
                }
            }
        }
        return volumes;
    }
}