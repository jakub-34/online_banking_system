package cz.muni.fi.pa165.banking.account.integration;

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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class BankAccountIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JmsTemplate jmsTemplate;

    private String customerId;

    private static RequestPostProcessor read() {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read"));
    }

    private static RequestPostProcessor write() {
        return jwt().authorities(
                new SimpleGrantedAuthority("SCOPE_test_read"),
                new SimpleGrantedAuthority("SCOPE_test_write"));
    }

    @BeforeEach
    void setUp() throws Exception {
        String customerBody = """
                {
                    "first_name": "Account",
                    "last_name": "Test",
                    "email": "account-it-%d@test.com"
                }
                """.formatted(System.nanoTime());

        String response = mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        customerId = com.jayway.jsonpath.JsonPath.read(response, "$.id").toString();
    }

    @Test
    void createAccount_validRequest_returnsCreated() throws Exception {
        String body = """
                {
                    "customer_id": %s,
                    "currency_code": "EUR"
                }
                """.formatted(customerId);

        mockMvc.perform(post("/accounts")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency_code").value("EUR"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.account_number", startsWith("ACC-")));
    }

    @Test
    void creditAndDebitAccount_updatesBalance() throws Exception {
        String accountBody = """
                {
                    "customer_id": %s,
                    "currency_code": "CZK"
                }
                """.formatted(customerId);

        String createResponse = mockMvc.perform(post("/accounts")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String accountId = com.jayway.jsonpath.JsonPath.read(createResponse, "$.id").toString();

        mockMvc.perform(put("/accounts/{id}/credit", accountId)
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 1000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000));

        mockMvc.perform(put("/accounts/{id}/debit", accountId)
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 300}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(700));
    }

    @Test
    void freezeAndUnfreezeAccount_lifecycle() throws Exception {
        String accountBody = """
                {
                    "customer_id": %s,
                    "currency_code": "CZK"
                }
                """.formatted(customerId);

        String createResponse = mockMvc.perform(post("/accounts")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String accountId = com.jayway.jsonpath.JsonPath.read(createResponse, "$.id").toString();

        mockMvc.perform(put("/accounts/{id}/freeze", accountId)
                        .with(write()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));

        mockMvc.perform(put("/accounts/{id}/unfreeze", accountId)
                        .with(write()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void closeAccount_zeroBalance_succeeds() throws Exception {
        String accountBody = """
                {
                    "customer_id": %s,
                    "currency_code": "CZK"
                }
                """.formatted(customerId);

        String createResponse = mockMvc.perform(post("/accounts")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String accountId = com.jayway.jsonpath.JsonPath.read(createResponse, "$.id").toString();

        mockMvc.perform(put("/accounts/{id}/close", accountId)
                        .with(write()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void findById_existingAccount_returnsOk() throws Exception {
        String accountBody = """
                {
                    "customer_id": %s,
                    "currency_code": "CZK"
                }
                """.formatted(customerId);

        String createResponse = mockMvc.perform(post("/accounts")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String accountId = com.jayway.jsonpath.JsonPath.read(createResponse, "$.id").toString();

        mockMvc.perform(get("/accounts/{id}", accountId)
                        .with(read())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer_id").value(Integer.parseInt(customerId)));
    }
}
