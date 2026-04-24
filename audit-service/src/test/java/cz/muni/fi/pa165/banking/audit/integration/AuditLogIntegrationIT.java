package cz.muni.fi.pa165.banking.audit.integration;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.data.repository.AlertRepository;
import cz.muni.fi.pa165.banking.audit.data.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AuditLogIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AlertRepository alertRepository;

    private AuditLog savedLog;
    private Alert savedAlert;

    @BeforeEach
    public void setup() {
        auditLogRepository.deleteAll();
        alertRepository.deleteAll();
        
        // Setup Audit Log
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(100L);
        log.setAction("CREATE");
        log.setPerformedBy("admin");
        log.setDetails("Integration test log");
        log.setTimestamp(LocalDateTime.now());
        savedLog = auditLogRepository.save(log);

        // Setup Alert
        Alert alert = new Alert();
        alert.setAccountId(100L);
        alert.setRuleType("TEST_RULE");
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setStatus(AlertStatus.OPEN);
        alert.setDescription("Test alert");
        savedAlert = alertRepository.save(alert);
    }

    @Test
    public void getAllAuditLogs_shouldReturnList() throws Exception {
        mockMvc.perform(get("/audit-logs")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].entity_type", is("ACCOUNT"))) 
                .andExpect(jsonPath("$[0].action", is("CREATE")));
    }

    @Test
    public void getAuditLogById_existingId_shouldReturnLog() throws Exception {
        mockMvc.perform(get("/audit-logs/" + savedLog.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entity_id", is(100))); 
    }

    @Test
    public void getAuditLogById_nonExistingId_shouldReturnNotFound() throws Exception {
        mockMvc.perform(get("/audit-logs/99999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void createAuditLog_shouldReturnCreatedOrOk() throws Exception {
        String payload = """
                {
                  "entity_type": "TRANSACTION",
                  "entity_id": 500,
                  "action": "UPDATE",
                  "performed_by": "system",
                  "details": "Integration test create"
                }
                """;

        mockMvc.perform(post("/audit-logs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().is2xxSuccessful());
    }


    @Test
    public void resolveAlert_existingId_shouldReturnOk() throws Exception {
        mockMvc.perform(put("/alerts/" + savedAlert.getId() + "/resolve")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    public void getAuditReport_shouldReturnOk() throws Exception {
        mockMvc.perform(get("/reports/activity")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }
}