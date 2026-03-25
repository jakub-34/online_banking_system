package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.facade.AuditReportFacade;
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
class AuditReportRestControllerTest {

    @Mock
    private AuditReportFacade auditReportFacade;

    @InjectMocks
    private AuditReportRestController auditReportRestController;

    @Test
    void getActivityReport_shouldReturnReportWithBothParams() {
        AuditReportDto expectedReport = new AuditReportDto();
        expectedReport.setActionCounts(Map.of("CREATE", 3L));
        expectedReport.setPeakUsageHours(Map.of(9, 2L));

        when(auditReportFacade.generateReport(7, 42L)).thenReturn(expectedReport);

        AuditReportDto result = auditReportRestController.getActivityReport(7, 42L);

        assertThat(result).isEqualTo(expectedReport);
        assertThat(result.getActionCounts()).containsEntry("CREATE", 3L);
        assertThat(result.getPeakUsageHours()).containsEntry(9, 2L);
        verify(auditReportFacade).generateReport(7, 42L);
    }

    @Test
    void getActivityReport_shouldReturnReportWithNullParams() {
        AuditReportDto expectedReport = new AuditReportDto();
        expectedReport.setActionCounts(Map.of("UPDATE", 10L));

        when(auditReportFacade.generateReport(null, null)).thenReturn(expectedReport);

        AuditReportDto result = auditReportRestController.getActivityReport(null, null);

        assertThat(result).isEqualTo(expectedReport);
        verify(auditReportFacade).generateReport(null, null);
    }
}
