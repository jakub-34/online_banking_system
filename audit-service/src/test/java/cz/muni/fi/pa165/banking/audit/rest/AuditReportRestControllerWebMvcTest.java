package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditReportDto;
import cz.muni.fi.pa165.banking.audit.facade.AuditReportFacade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuditReportRestController.class})
class AuditReportRestControllerWebMvcTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditReportFacade auditReportFacade;

    @Test
    void getActivityReport_shouldReturn200WithNoParams() throws Exception {
        AuditReportDto report = new AuditReportDto();
        report.setActionCounts(Map.of("CREATE", 5L, "UPDATE", 3L));
        report.setPeakUsageHours(Map.of(9, 4L));
        report.setMostActiveAccounts(Map.of(1L, 3L));
        report.setTotalVolumesByCurrency(Map.of("CZK", new BigDecimal("1500.00")));

        when(auditReportFacade.generateReport(null, null)).thenReturn(report);

        String responseJson = mockMvc.perform(get("/reports/activity")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AuditReportDto result = JSON_MAPPER.readValue(responseJson, AuditReportDto.class);
        assertThat(result.getActionCounts()).containsEntry("CREATE", 5L);
        assertThat(result.getActionCounts()).containsEntry("UPDATE", 3L);

        verify(auditReportFacade).generateReport(null, null);
    }

    @Test
    void getActivityReport_shouldReturn200WithDaysAndAccountIdParams() throws Exception {
        AuditReportDto report = new AuditReportDto();
        report.setActionCounts(Map.of("TRANSFER", 2L));
        report.setTotalVolumesByCurrency(Map.of("EUR", new BigDecimal("800.00")));

        when(auditReportFacade.generateReport(7, 42L)).thenReturn(report);

        String responseJson = mockMvc.perform(get("/reports/activity")
                        .param("days", "7")
                        .param("accountId", "42")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AuditReportDto result = JSON_MAPPER.readValue(responseJson, AuditReportDto.class);
        assertThat(result.getActionCounts()).containsEntry("TRANSFER", 2L);

        verify(auditReportFacade).generateReport(7, 42L);
    }
}
