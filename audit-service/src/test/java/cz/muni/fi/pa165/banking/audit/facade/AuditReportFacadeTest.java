package cz.muni.fi.pa165.banking.audit.facade;

import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.service.AuditReportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditReportFacadeTest {

    @Mock
    private AuditReportService auditReportService;

    @InjectMocks
    private AuditReportFacade auditReportFacade;

    @Test
    void generateReport_shouldDelegateToServiceWithAllParams() {
        AuditReportDto expectedReport = new AuditReportDto();
        expectedReport.setActionCounts(Map.of("CREATE", 5L, "UPDATE", 2L));

        when(auditReportService.generateReport(7, 42L)).thenReturn(expectedReport);

        AuditReportDto result = auditReportFacade.generateReport(7, 42L);

        assertThat(result).isEqualTo(expectedReport);
        assertThat(result.getActionCounts()).containsEntry("CREATE", 5L);
        verify(auditReportService).generateReport(7, 42L);
    }

    @Test
    void generateReport_shouldDelegateWithNullParams() {
        AuditReportDto expectedReport = new AuditReportDto();
        expectedReport.setActionCounts(Map.of("DELETE", 1L));

        when(auditReportService.generateReport(null, null)).thenReturn(expectedReport);

        AuditReportDto result = auditReportFacade.generateReport(null, null);

        assertThat(result).isEqualTo(expectedReport);
        verify(auditReportService).generateReport(null, null);
    }
}
