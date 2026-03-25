package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.facade.AlertFacade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AlertRestController.class})
class AlertRestControllerWebMvcTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertFacade alertFacade;

    @Test
    void getAllAlerts_shouldReturn200WithList() throws Exception {
        AlertBasicViewDto dto1 = new AlertBasicViewDto();
        dto1.setId(1L);
        dto1.setStatus(AlertStatus.OPEN);
        dto1.setSeverity(AlertSeverity.HIGH);
        AlertBasicViewDto dto2 = new AlertBasicViewDto();
        dto2.setId(2L);
        dto2.setStatus(AlertStatus.RESOLVED);

        when(alertFacade.getAllAlerts()).thenReturn(List.of(dto1, dto2));

        String responseJson = mockMvc.perform(get("/alerts")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AlertBasicViewDto[] result = JSON_MAPPER.readValue(responseJson, AlertBasicViewDto[].class);
        assertThat(result).hasSize(2);
        assertThat(result[0].getId()).isEqualTo(1L);
        assertThat(result[0].getStatus()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    void getAlertsByStatus_shouldReturn200WithFilteredList() throws Exception {
        AlertBasicViewDto dto = new AlertBasicViewDto();
        dto.setId(3L);
        dto.setStatus(AlertStatus.OPEN);
        dto.setSeverity(AlertSeverity.LOW);
        dto.setCreatedAt(LocalDateTime.now());

        when(alertFacade.getAlertsByStatus(AlertStatus.OPEN)).thenReturn(List.of(dto));

        String responseJson = mockMvc.perform(get("/alerts/status/{status}", "OPEN")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AlertBasicViewDto[] result = JSON_MAPPER.readValue(responseJson, AlertBasicViewDto[].class);
        assertThat(result).hasSize(1);
        assertThat(result[0].getStatus()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    void resolveAlert_shouldReturn200WithDetailedDto() throws Exception {
        AlertDetailedViewDto detailedDto = new AlertDetailedViewDto();
        detailedDto.setId(5L);
        detailedDto.setStatus(AlertStatus.RESOLVED);
        detailedDto.setSeverity(AlertSeverity.HIGH);
        detailedDto.setRuleType("HIGH_VELOCITY_ACTIVITY");
        detailedDto.setAccountId(10L);

        when(alertFacade.resolveAlert(5L)).thenReturn(detailedDto);

        String responseJson = mockMvc.perform(put("/alerts/{id}/resolve", 5L)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AlertDetailedViewDto result = JSON_MAPPER.readValue(responseJson, AlertDetailedViewDto.class);
        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(result.getRuleType()).isEqualTo("HIGH_VELOCITY_ACTIVITY");
    }

    @Test
    void resolveAlert_shouldReturn404WhenAlertNotFound() throws Exception {
        when(alertFacade.resolveAlert(99L))
                .thenThrow(new ResourceNotFoundException("Alert with ID 99 not found"));

        String responseJson = mockMvc.perform(put("/alerts/{id}/resolve", 99L)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(responseJson).contains("99");
    }
}
