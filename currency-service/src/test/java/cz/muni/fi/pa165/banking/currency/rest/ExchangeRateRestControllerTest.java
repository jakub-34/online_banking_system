package cz.muni.fi.pa165.banking.currency.rest;

import cz.muni.fi.pa165.banking.currency.api.ConvertRequestDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.facade.ExchangeRateFacade;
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

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {ExchangeRateRestController.class})
@Import({SecurityConfig.class, TestSecurityConfig.class})
@ActiveProfiles("test")
class ExchangeRateRestControllerTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExchangeRateFacade exchangeRateFacade;

    private ExchangeRateDto rateDto;
    private ExchangeRateCreateDto rateCreateDto;

    @BeforeEach
    void setUp() {
        rateDto = TestDataFactory.exchangeRateDto();
        rateCreateDto = TestDataFactory.exchangeRateCreateDto();
    }

    @Test
    void findById_ReturnsOkAndDto() throws Exception {
        Mockito.when(exchangeRateFacade.findById(1L)).thenReturn(rateDto);

        mockMvc.perform(get("/exchange-rates/{id}", 1L)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void findByFromAndTo_ReturnsOkAndDto() throws Exception {
        Mockito.when(exchangeRateFacade.findByFromAndTo("CZK", "EUR")).thenReturn(rateDto);

        mockMvc.perform(get("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .param("from", "CZK")
                        .param("to", "EUR")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void findAll_ReturnsOkAndListOfDtos() throws Exception {
        Mockito.when(exchangeRateFacade.findAll()).thenReturn(List.of(rateDto));

        mockMvc.perform(get("/exchange-rates/all")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_read")))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void save_ValidDto_ReturnsCreatedAndDto() throws Exception {
        Mockito.when(exchangeRateFacade.save(any(ExchangeRateCreateDto.class))).thenReturn(rateDto);

        mockMvc.perform(post("/exchange-rates")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(JSON_MAPPER.writeValueAsString(rateCreateDto))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isCreated());
    }

    @Test
    void convert_ValidRequest_ReturnsOkAndAmount() throws Exception {
        ConvertRequestDto requestDto = TestDataFactory.convertRequestDto();
        Mockito.when(exchangeRateFacade.convert(any(ConvertRequestDto.class))).thenReturn(new BigDecimal("40.00"));

        mockMvc.perform(post("/exchange-rates/convert")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write")))
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(JSON_MAPPER.writeValueAsString(requestDto))
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk());
    }

    @Test
    void deleteById_ReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/exchange-rates/{id}", 1L)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_test_write"))))
                .andExpect(status().isNoContent());
    }
}
