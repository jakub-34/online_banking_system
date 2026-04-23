package cz.muni.fi.pa165.banking.currency.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CurrencyIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JmsTemplate jmsTemplate;

    @Test
    void createAndRetrieveCurrency_fullLifecycle() throws Exception {
        String code = uniqueCode("C");
        String body = """
                {
                    "code": "%s",
                    "name": "Currency %s",
                    "symbol": "%s"
                }
                """.formatted(code, code, code);

        String response = mockMvc.perform(post("/currencies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(response, "$.id").toString();

        mockMvc.perform(get("/currencies/{id}", id)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code));

        mockMvc.perform(get("/currencies/code/{code}", code.toLowerCase())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code));

        verify(jmsTemplate).convertAndSend(eq("audit.logs.queue"), anyString());
    }

    @Test
    void createCurrency_duplicateCodeIgnoringCase_returnsBadRequest() throws Exception {
        String code = uniqueCode("D");
        String body = """
                {
                    "code": "%s",
                    "name": "Currency %s",
                    "symbol": "%s"
                }
                """.formatted(code, code, code);

        mockMvc.perform(post("/currencies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        String duplicateBody = """
                {
                    "code": "%s",
                    "name": "Duplicate %s",
                    "symbol": "%s"
                }
                """.formatted(code.toLowerCase(), code, code);

        mockMvc.perform(post("/currencies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteCurrency_removesCurrency() throws Exception {
        String code = uniqueCode("X");
        String body = """
                {
                    "code": "%s",
                    "name": "Currency %s",
                    "symbol": "%s"
                }
                """.formatted(code, code, code);

        String response = mockMvc.perform(post("/currencies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(response, "$.id").toString();

        mockMvc.perform(delete("/currencies/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/currencies/{id}", id)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(jmsTemplate, times(2)).convertAndSend(eq("audit.logs.queue"), anyString());
    }

    @Test
    void createCurrency_whenAuditFails_rollsBackPersistedCurrency() throws Exception {
        String code = uniqueCode("F");
        String body = """
                {
                    "code": "%s",
                    "name": "Currency %s",
                    "symbol": "%s"
                }
                """.formatted(code, code, code);
        doThrow(new RuntimeException("broker unavailable"))
                .when(jmsTemplate)
                .convertAndSend(eq("audit.logs.queue"), anyString());

        mockMvc.perform(post("/currencies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is5xxServerError());

        mockMvc.perform(get("/currencies/code/{code}", code)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    private String uniqueCode(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 2).toUpperCase();
        return prefix + suffix;
    }
}
