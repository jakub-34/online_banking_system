package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.facade.AuditReportFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
@Validated
@Tag(name = "Audit Reports", description = "Endpoints for generating statistical reports from audit logs")
public class AuditReportRestController {

    private final AuditReportFacade auditReportFacade;

    public AuditReportRestController(AuditReportFacade auditReportFacade) {
        this.auditReportFacade = auditReportFacade;
    }

    @GetMapping("/activity")
    @Operation(
            summary = "Generate activity report", 
            description = "Generates a statistical report of transaction volumes and account activity. Can be filtered by days and specific account ID."
    )
    public AuditReportDto getActivityReport(
            @Parameter(description = "Number of past days to include (default: all time)")
            @Min(value = 0, message = "Days parameter cannot be negative")
            @RequestParam(required = false) Integer days,
            
            @Parameter(description = "Filter by specific account ID (default: global report)")
            @RequestParam(required = false) Long accountId) {
        
        return auditReportFacade.generateReport(days, accountId);
    }
}