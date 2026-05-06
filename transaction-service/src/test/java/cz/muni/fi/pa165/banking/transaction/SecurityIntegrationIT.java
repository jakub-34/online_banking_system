package cz.muni.fi.pa165.banking.transaction;

import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.util.TestSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the OAuth2 Resource Server scope-per-endpoint mapping:
 * - unauthenticated requests are rejected (401)
 * - read-scope tokens cannot perform writes (403)
 * - write-scope tokens can perform writes (2xx)
 * - actuator/health and /actuator/prometheus are publicly accessible.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class SecurityIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountClient accountClient;

    @MockitoBean
    private CurrencyClient currencyClient;

    @MockitoBean
    private AuditLogMessageProducer auditLogMessageProducer;

    private static final String DEPOSIT_JSON = """
            {
              "account_id": 1,
              "amount": 100.00
            }
            """;

    @Test
    void getTransaction_noToken_returns401() throws Exception {
        mockMvc.perform(get("/transactions/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void getTransactionsForAccount_withReadScope_returns200() throws Exception {
        mockMvc.perform(get("/transactions/account/1")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_read"))))
                .andExpect(status().isOk());
    }

    @Test
    void getScheduledPaymentsForAccount_withReadScope_returns200() throws Exception {
        mockMvc.perform(get("/scheduled-payments/account/1")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_read"))))
                .andExpect(status().isOk());
    }

    @Test
    void postDeposit_withReadScopeOnly_returns403() throws Exception {
        mockMvc.perform(post("/transactions/deposit")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_read")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEPOSIT_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteAdminData_withWriteScope_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/admin/data")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_write"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void actuatorHealth_isPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void actuatorPrometheus_isPublic() throws Exception {
        mockMvc.perform(get("/actuator/prometheus")).andExpect(status().isOk());
    }
}
