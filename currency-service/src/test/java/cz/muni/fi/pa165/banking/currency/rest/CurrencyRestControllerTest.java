package cz.muni.fi.pa165.banking.currency.rest;

import cz.muni.fi.pa165.banking.currency.api.CurrencyCreateDto;
import cz.muni.fi.pa165.banking.currency.api.CurrencyDto;
import cz.muni.fi.pa165.banking.currency.facade.CurrencyFacade;
import cz.muni.fi.pa165.banking.currency.util.TestDataFactory;
import cz.muni.fi.pa165.banking.currency.config.SecurityConfig;
import cz.muni.fi.pa165.banking.currency.util.TestSecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {CurrencyRestController.class})
@Import({SecurityConfig.class, TestSecurityConfig.class})
@ActiveProfiles("test")
class CurrencyRestControllerTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CurrencyFacade currencyFacade;

    private CurrencyDto currencyDto;
    private CurrencyCreateDto currencyCreateDto;

    @BeforeEach
    void setUp() {
        currencyDto = TestDataFactory.currencyDtoCzk();
        currencyCreateDto = TestDataFactory.currencyCreateDtoCzk();
    }

    @Test
    void findById_ReturnsOkAndDto() throws Exception {
        Mockito.when(currencyFacade.findById(1L)).thenReturn(currencyDto);

        mockMvc.perform(get("/currencies/{id}", 1L)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void findByCode_ReturnsOkAndDto() throws Exception {
        Mockito.when(currencyFacade.findByCode("CZK")).thenReturn(currencyDto);

        mockMvc.perform(get("/currencies/code/{code}", "CZK")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void findAll_ReturnsOkAndListOfDtos() throws Exception {
        Mockito.when(currencyFacade.findAll()).thenReturn(List.of(currencyDto));

        mockMvc.perform(get("/currencies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void create_ValidDto_ReturnsCreatedAndDto() throws Exception {
        Mockito.when(currencyFacade.create(any(CurrencyCreateDto.class))).thenReturn(currencyDto);

        mockMvc.perform(post("/currencies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(JSON_MAPPER.writeValueAsString(currencyCreateDto))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isCreated());
    }

    @Test
    void deleteById_ReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/currencies/{id}", 1L)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void missingRoute_ReturnsNotFoundInsteadOfInternalServerError() throws Exception {
        mockMvc.perform(get("/missing-route")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("404 NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/missing-route"));
    }
}
