package cz.muni.fi.pa165.banking.audit.integration;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AuditLogIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private AuditLog savedLog;

    @BeforeEach
    public void setup() {
        auditLogRepository.deleteAll();
        
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(100L);
        log.setAction("CREATE");
        log.setPerformedBy("admin");
        log.setDetails("Integration test log");
        log.setTimestamp(LocalDateTime.now());
        
        savedLog = auditLogRepository.save(log);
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
}