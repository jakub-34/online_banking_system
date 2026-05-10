package cz.muni.fi.pa165.banking.currency.integration;

import com.jayway.jsonpath.JsonPath;
import cz.muni.fi.pa165.banking.currency.util.TestSecurityConfig;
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

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class ExchangeRateIntegrationIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JmsTemplate jmsTemplate;

    @Test
    void createFindAndConvertExchangeRate_fullLifecycle() throws Exception {
        String fromCode = uniqueCode("A");
        String toCode = uniqueCode("B");
        createCurrency(fromCode);
        createCurrency(toCode);

        String body = """
                {
                    "from_currency_code": "%s",
                    "to_currency_code": "%s",
                    "rate": 0.04
                }
                """.formatted(fromCode.toLowerCase(), toCode.toLowerCase());

        String response = mockMvc.perform(post("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.from_currency_code").value(fromCode))
                .andExpect(jsonPath("$.to_currency_code").value(toCode))
                .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(response, "$.id").toString();

        mockMvc.perform(get("/exchange-rates/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rate").value(0.04));

        mockMvc.perform(get("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .param("from", fromCode.toLowerCase())
                        .param("to", toCode.toLowerCase())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from_currency_code").value(fromCode))
                .andExpect(jsonPath("$.to_currency_code").value(toCode));

        mockMvc.perform(post("/exchange-rates/convert")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "from_currency_code": "%s",
                                    "to_currency_code": "%s",
                                    "amount": 100
                                }
                                """.formatted(fromCode.toLowerCase(), toCode.toLowerCase())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(4.00));

        verify(jmsTemplate, times(3)).convertAndSend(eq("audit.logs.queue"), anyString());
    }

    @Test
    void convert_sameCurrency_returnsOriginalAmount() throws Exception {
        String code = uniqueCode("S");
        createCurrency(code);

        mockMvc.perform(post("/exchange-rates/convert")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "from_currency_code": "%s",
                                    "to_currency_code": "%s",
                                    "amount": 100.50
                                }
                                """.formatted(code, code.toLowerCase())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(100.50));
    }

    @Test
    void createExchangeRate_missingCurrency_returnsBadRequest() throws Exception {
        String fromCode = uniqueCode("M");
        String toCode = uniqueCode("N");

        mockMvc.perform(post("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "from_currency_code": "%s",
                                    "to_currency_code": "%s",
                                    "rate": 1.25
                                }
                                """.formatted(fromCode, toCode)))
                .andExpect(status().isBadRequest());

        verify(jmsTemplate, times(0)).convertAndSend(eq("audit.logs.queue"), anyString());
    }

    @Test
    void deleteExchangeRate_removesExchangeRate() throws Exception {
        String fromCode = uniqueCode("Q");
        String toCode = uniqueCode("R");
        createCurrency(fromCode);
        createCurrency(toCode);

        String response = mockMvc.perform(post("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "from_currency_code": "%s",
                                    "to_currency_code": "%s",
                                    "rate": 2.50
                                }
                                """.formatted(fromCode, toCode)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = JsonPath.read(response, "$.id").toString();

        mockMvc.perform(delete("/exchange-rates/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/exchange-rates/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(jmsTemplate, times(4)).convertAndSend(eq("audit.logs.queue"), anyString());
    }

    @Test
    void createExchangeRate_whenAuditFails_rollsBackPersistedExchangeRate() throws Exception {
        String fromCode = uniqueCode("T");
        String toCode = uniqueCode("U");
        createCurrency(fromCode);
        createCurrency(toCode);
        doThrow(new RuntimeException("broker unavailable"))
                .when(jmsTemplate)
                .convertAndSend(eq("audit.logs.queue"), anyString());

        mockMvc.perform(post("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "from_currency_code": "%s",
                                    "to_currency_code": "%s",
                                    "rate": 1.75
                                }
                                """.formatted(fromCode, toCode)))
                .andExpect(status().is5xxServerError());

        mockMvc.perform(get("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .param("from", fromCode)
                        .param("to", toCode)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    private void createCurrency(String code) throws Exception {
        mockMvc.perform(post("/currencies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "code": "%s",
                                    "name": "Currency %s",
                                    "symbol": "%s"
                                }
                                """.formatted(code, code, code)))
                .andExpect(status().isCreated());
    }

    private String uniqueCode(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 2).toUpperCase();
        return prefix + suffix;
    }
}
