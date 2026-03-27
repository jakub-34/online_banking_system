package cz.muni.fi.pa165.banking.audit.facade;

import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.service.AuditReportService;
import org.springframework.stereotype.Service;

@Service
public class AuditReportFacade {

    private final AuditReportService auditReportService;

    public AuditReportFacade(AuditReportService auditReportService) {
        this.auditReportService = auditReportService;
    }

    public AuditReportDto generateReport(Integer days, Long accountId) {
        return auditReportService.generateReport(days, accountId);
    }
}