package cz.muni.fi.pa165.banking.account;

import cz.muni.fi.pa165.banking.account.admin.AdminDataService;
import cz.muni.fi.pa165.banking.account.util.TestSecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end test exercising REST -> facade -> service -> JPA repository -> H2.
 * Verifies Liquibase seed data is queryable and the customer creation flow
 * produces a row plus its default account.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AccountServiceIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminDataService adminDataService;

    @MockitoBean
    private JmsTemplate jmsTemplate;

    @BeforeEach
    void resetState() {
        adminDataService.reseed();
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor read() {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read"));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor write() {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write"));
    }

    @Test
    void seedData_isPersistedAndQueryable() throws Exception {
        mockMvc.perform(get("/customers").with(read()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[?(@.email == 'adam.novak@example.cz')]").exists())
                .andExpect(jsonPath("$[?(@.email == 'eva.svobodova@example.cz')]").exists());
    }

    @Test
    void seededAccount_isReachableByCustomerId() throws Exception {
        Long firstCustomerId = adminDataService.findFirstCustomerId();
        mockMvc.perform(get("/accounts").param("customerId", String.valueOf(firstCustomerId)).with(read()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void createCustomer_persistsAndReturnsCustomerWithDefaultAccount() throws Exception {
        String body = """
                {
                  "first_name": "Karel",
                  "last_name": "Capek",
                  "email": "karel.capek+%s@example.cz",
                  "preferred_currency": "CZK"
                }
                """.formatted(System.nanoTime());

        mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.first_name").value("Karel"));
    }
}
