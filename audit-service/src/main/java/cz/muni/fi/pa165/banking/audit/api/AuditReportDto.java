package cz.muni.fi.pa165.banking.audit.api;

import java.math.BigDecimal;
import java.util.Map;

/**
 * DTO pro přenos vypočítaných statistik z auditních logů.
 */
public class AuditReportDto {

    private Map<String, Long> actionCounts;

    private Map<Integer, Long> peakUsageHours;

    private Map<Long, Long> mostActiveAccounts;

    private Map<String, BigDecimal> totalVolumesByCurrency;

    public AuditReportDto() {
    }


    public Map<String, Long> getActionCounts() {
        return actionCounts;
    }

    public void setActionCounts(Map<String, Long> actionCounts) {
        this.actionCounts = actionCounts;
    }

    public Map<Integer, Long> getPeakUsageHours() {
        return peakUsageHours;
    }

    public void setPeakUsageHours(Map<Integer, Long> peakUsageHours) {
        this.peakUsageHours = peakUsageHours;
    }

    public Map<Long, Long> getMostActiveAccounts() {
        return mostActiveAccounts;
    }

    public void setMostActiveAccounts(Map<Long, Long> mostActiveAccounts) {
        this.mostActiveAccounts = mostActiveAccounts;
    }

    public Map<String, BigDecimal> getTotalVolumesByCurrency() {
        return totalVolumesByCurrency;
    }

    public void setTotalVolumesByCurrency(Map<String, BigDecimal> totalVolumesByCurrency) {
        this.totalVolumesByCurrency = totalVolumesByCurrency;
    }
}