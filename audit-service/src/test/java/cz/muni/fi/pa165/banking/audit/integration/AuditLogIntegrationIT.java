package cz.muni.fi.pa165.banking.audit.integration;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import cz.muni.fi.pa165.banking.audit.util.TestSecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
@Transactional
public class AuditLogIntegrationIT {

    private static final String READ_SCOPE = "SCOPE_test_read";
    private static final String WRITE_SCOPE = "SCOPE_test_write";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AlertRepository alertRepository;

    private AuditLog savedLog;
    private Alert savedAlert;

    private static RequestPostProcessor jwtWithScope(String scope) {
        return jwt().authorities(new SimpleGrantedAuthority(scope));
    }

    @BeforeEach
    public void setup() {
        alertRepository.deleteAll();
        auditLogRepository.deleteAll();

        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(100L);
        log.setAction("CREATE");
        log.setPerformedBy("admin");
        log.setDetails("Integration test log");
        log.setTimestamp(LocalDateTime.now());
        savedLog = auditLogRepository.save(log);

        Alert alert = new Alert();
        alert.setAccountId(100L);
        alert.setRuleType("TEST_RULE");
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setStatus(AlertStatus.OPEN);
        alert.setDescription("Test alert");
        savedAlert = alertRepository.save(alert);
    }

    @Test
    public void getAllAuditLogs_shouldReturnPageWithReadScope() throws Exception {
        mockMvc.perform(get("/audit-logs")
                        .with(jwtWithScope(READ_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].entity_type", is("ACCOUNT")))
                .andExpect(jsonPath("$.content[0].action", is("CREATE")))
                .andExpect(jsonPath("$.total_elements", is(1)));
    }

    @Test
    public void getAllAuditLogs_withoutToken_shouldReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/audit-logs")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void getAllAuditLogs_withWriteScope_shouldReturnForbidden() throws Exception {
        mockMvc.perform(get("/audit-logs")
                        .with(jwtWithScope(WRITE_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    public void getAuditLogById_existingId_shouldReturnLogWithReadScope() throws Exception {
        mockMvc.perform(get("/audit-logs/" + savedLog.getId())
                        .with(jwtWithScope(READ_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entity_id", is(100)));
    }

    @Test
    public void getAuditLogById_nonExistingId_shouldReturnNotFoundWithReadScope() throws Exception {
        mockMvc.perform(get("/audit-logs/99999")
                        .with(jwtWithScope(READ_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void createAuditLog_shouldReturnCreatedWithWriteScope() throws Exception {
        mockMvc.perform(post("/audit-logs")
                        .with(jwtWithScope(WRITE_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(auditLogPayload()))
                .andExpect(status().isCreated());
    }

    @Test
    public void createAuditLog_withReadScope_shouldReturnForbidden() throws Exception {
        mockMvc.perform(post("/audit-logs")
                        .with(jwtWithScope(READ_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(auditLogPayload()))
                .andExpect(status().isForbidden());
    }

    @Test
    public void resolveAlert_existingId_shouldReturnOkWithWriteScope() throws Exception {
        mockMvc.perform(put("/alerts/" + savedAlert.getId() + "/resolve")
                        .with(jwtWithScope(WRITE_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    public void getAuditReport_shouldReturnOkWithReadScope() throws Exception {
        mockMvc.perform(get("/reports/activity")
                        .with(jwtWithScope(READ_SCOPE))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    private static String auditLogPayload() {
        return """
                {
                  "entity_type": "TRANSACTION",
                  "entity_id": 500,
                  "action": "UPDATE",
                  "performed_by": "system",
                  "details": "Integration test create"
                }
                """;
    }
}
