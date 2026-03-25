package cz.muni.fi.pa165.banking.audit.rest;

import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.facade.AuditLogFacade;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuditLogRestController.class})
class AuditLogRestControllerWebMvcTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogFacade auditLogFacade;

    @Test
    void createLog_shouldReturn201WithDetailedDto() throws Exception {
        AuditLogDetailedViewDto detailedDto = new AuditLogDetailedViewDto();
        detailedDto.setId(1L);
        detailedDto.setEntityType("ACCOUNT");
        detailedDto.setEntityId(10L);
        detailedDto.setAction("CREATE");
        detailedDto.setPerformedBy("admin");
        detailedDto.setTimestamp(LocalDateTime.of(2026, 1, 1, 10, 0));

        when(auditLogFacade.createAuditLog(any())).thenReturn(detailedDto);

        String requestBody = """
                {
                    "entity_type": "ACCOUNT",
                    "entity_id": 10,
                    "action": "CREATE",
                    "performed_by": "admin"
                }
                """;

        String responseJson = mockMvc.perform(post("/audit-logs")
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(requestBody)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AuditLogDetailedViewDto result = JSON_MAPPER.readValue(responseJson, AuditLogDetailedViewDto.class);
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEntityType()).isEqualTo("ACCOUNT");
        assertThat(result.getAction()).isEqualTo("CREATE");
        assertThat(result.getPerformedBy()).isEqualTo("admin");
    }

    @Test
    void createLog_shouldReturn400WhenEntityTypeIsInvalid() throws Exception {
        String invalidBody = """
                {
                    "entity_type": "INVALID_TYPE",
                    "entity_id": 1,
                    "action": "CREATE",
                    "performed_by": "admin"
                }
                """;

        mockMvc.perform(post("/audit-logs")
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(invalidBody)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createLog_shouldReturn400WhenRequiredFieldsAreMissing() throws Exception {
        // Missing action and performed_by
        String invalidBody = """
                {
                    "entity_type": "ACCOUNT",
                    "entity_id": 1
                }
                """;

        mockMvc.perform(post("/audit-logs")
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(invalidBody)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllLogs_shouldReturn200WithList() throws Exception {
        AuditLogBasicViewDto dto1 = new AuditLogBasicViewDto();
        dto1.setId(1L);
        dto1.setEntityType("ACCOUNT");
        AuditLogBasicViewDto dto2 = new AuditLogBasicViewDto();
        dto2.setId(2L);
        dto2.setEntityType("TRANSACTION");

        when(auditLogFacade.getAllLogs()).thenReturn(List.of(dto1, dto2));

        String responseJson = mockMvc.perform(get("/audit-logs")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AuditLogBasicViewDto[] result = JSON_MAPPER.readValue(responseJson, AuditLogBasicViewDto[].class);
        assertThat(result).hasSize(2);
        assertThat(result[0].getEntityType()).isEqualTo("ACCOUNT");
        assertThat(result[1].getEntityType()).isEqualTo("TRANSACTION");
    }

    @Test
    void getLogById_shouldReturn200WithDetailedDto() throws Exception {
        AuditLogDetailedViewDto detailedDto = new AuditLogDetailedViewDto();
        detailedDto.setId(7L);
        detailedDto.setEntityType("TRANSACTION");
        detailedDto.setPerformedBy("system");

        when(auditLogFacade.getLogById(7L)).thenReturn(detailedDto);

        String responseJson = mockMvc.perform(get("/audit-logs/{id}", 7L)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AuditLogDetailedViewDto result = JSON_MAPPER.readValue(responseJson, AuditLogDetailedViewDto.class);
        assertThat(result.getId()).isEqualTo(7L);
        assertThat(result.getEntityType()).isEqualTo("TRANSACTION");
        assertThat(result.getPerformedBy()).isEqualTo("system");
    }

    @Test
    void getLogById_shouldReturn404WhenLogNotFound() throws Exception {
        when(auditLogFacade.getLogById(99L))
                .thenThrow(new ResourceNotFoundException("Audit log with ID 99 not found"));

        String responseJson = mockMvc.perform(get("/audit-logs/{id}", 99L)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(responseJson).contains("99");
    }

    @Test
    void getLogsByEntity_shouldReturn200WithList() throws Exception {
        AuditLogBasicViewDto dto = new AuditLogBasicViewDto();
        dto.setId(1L);
        dto.setEntityType("ACCOUNT");
        dto.setEntityId(42L);
        dto.setAction("UPDATE");

        when(auditLogFacade.getLogsByEntity(42L, "ACCOUNT")).thenReturn(List.of(dto));

        String responseJson = mockMvc.perform(get("/audit-logs/entity/{entityType}/{entityId}", "ACCOUNT", 42L)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        AuditLogBasicViewDto[] result = JSON_MAPPER.readValue(responseJson, AuditLogBasicViewDto[].class);
        assertThat(result).hasSize(1);
        assertThat(result[0].getEntityType()).isEqualTo("ACCOUNT");
        assertThat(result[0].getEntityId()).isEqualTo(42L);
    }
}
