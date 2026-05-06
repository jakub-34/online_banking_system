package cz.muni.fi.pa165.banking.account;

import cz.muni.fi.pa165.banking.account.util.TestSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jms.core.JmsTemplate;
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
    private JmsTemplate jmsTemplate;

    private static final String CUSTOMER_JSON = """
            {
              "first_name": "Jana",
              "last_name": "Testovaci",
              "email": "jana.testovaci@example.cz",
              "preferred_currency": "CZK"
            }
            """;

    @Test
    void getCustomers_noToken_returns401() throws Exception {
        mockMvc.perform(get("/customers")).andExpect(status().isUnauthorized());
    }

    @Test
    void getCustomers_withReadScope_returns200() throws Exception {
        mockMvc.perform(get("/customers").with(jwt().jwt(j -> j.claim("scope", "test_read"))
                        .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_read"))))
                .andExpect(status().isOk());
    }

    @Test
    void postCustomers_withReadScopeOnly_returns403() throws Exception {
        mockMvc.perform(post("/customers")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_read")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CUSTOMER_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void postCustomers_withWriteScope_returns2xx() throws Exception {
        mockMvc.perform(post("/customers")
                        .with(jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CUSTOMER_JSON))
                .andExpect(status().is2xxSuccessful());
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
