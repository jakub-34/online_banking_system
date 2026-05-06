package cz.muni.fi.pa165.banking.account.integration;

import cz.muni.fi.pa165.banking.account.util.TestSecurityConfig;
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class CustomerIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JmsTemplate jmsTemplate;

    private static RequestPostProcessor read() {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read"));
    }

    private static RequestPostProcessor write() {
        return jwt().authorities(
                new SimpleGrantedAuthority("SCOPE_test_read"),
                new SimpleGrantedAuthority("SCOPE_test_write"));
    }

    @Test
    void createAndRetrieveCustomer_fullLifecycle() throws Exception {
        String createBody = """
                {
                    "first_name": "Integration",
                    "last_name": "Test",
                    "email": "integration@test.com",
                    "preferred_currency": "CZK"
                }
                """;

        String response = mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("integration@test.com"))
                .andExpect(jsonPath("$.accounts", hasSize(1)))
                .andReturn().getResponse().getContentAsString();

        String id = com.jayway.jsonpath.JsonPath.read(response, "$.id").toString();

        mockMvc.perform(get("/customers/{id}", id)
                        .with(read())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first_name").value("Integration"));
    }

    @Test
    void updateCustomer_updatesFields() throws Exception {
        String createBody = """
                {
                    "first_name": "Original",
                    "last_name": "Name",
                    "email": "update-it@test.com"
                }
                """;

        String response = mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = com.jayway.jsonpath.JsonPath.read(response, "$.id").toString();

        String updateBody = """
                {
                    "first_name": "Updated",
                    "last_name": "Name",
                    "email": "update-it@test.com"
                }
                """;

        mockMvc.perform(put("/customers/{id}", id)
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first_name").value("Updated"));
    }

    @Test
    void deleteCustomer_removesCustomer() throws Exception {
        String createBody = """
                {
                    "first_name": "ToDelete",
                    "last_name": "Customer",
                    "email": "delete-it@test.com"
                }
                """;

        String response = mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = com.jayway.jsonpath.JsonPath.read(response, "$.id").toString();

        mockMvc.perform(delete("/customers/{id}", id).with(write()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/customers/{id}", id)
                        .with(read())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void createCustomer_duplicateEmail_returnsBadRequest() throws Exception {
        String body = """
                {
                    "first_name": "First",
                    "last_name": "Customer",
                    "email": "duplicate-it@test.com"
                }
                """;

        mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        String duplicateBody = """
                {
                    "first_name": "Second",
                    "last_name": "Customer",
                    "email": "duplicate-it@test.com"
                }
                """;

        mockMvc.perform(post("/customers")
                        .with(write())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateBody))
                .andExpect(status().isBadRequest());
    }
}
