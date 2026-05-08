package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.facade.ScheduledPaymentFacade;
import cz.muni.fi.pa165.banking.transaction.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ScheduledPaymentRestController.class})
@AutoConfigureMockMvc(addFilters = false)
class ScheduledPaymentRestControllerWebMvcTest {

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScheduledPaymentFacade facade;

    @Test
    void create_validBody_returnsCreated() throws Exception {
        ScheduledPaymentDetailedViewDto dto = TestDataFactory.createScheduledPaymentDetailedViewDto();
        Mockito.when(facade.create(Mockito.any())).thenReturn(dto);

        String body = JSON.writeValueAsString(TestDataFactory.createScheduledPaymentCreateDto());

        mockMvc.perform(post("/scheduled-payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void getScheduledPayment_existing_returnsOk() throws Exception {
        Mockito.when(facade.findById(200L))
                .thenReturn(TestDataFactory.createScheduledPaymentDetailedViewDto());

        mockMvc.perform(get("/scheduled-payments/{id}", 200L))
                .andExpect(status().isOk());
    }

    @Test
    void getScheduledPayment_notFound_returnsNotFound() throws Exception {
        Mockito.when(facade.findById(404L))
                .thenThrow(new ResourceNotFoundException("Scheduled payment not found with id: 404"));

        mockMvc.perform(get("/scheduled-payments/{id}", 404L))
                .andExpect(status().isNotFound());
    }

    @Test
    void getScheduledPaymentsForAccount_returnsOk() throws Exception {
        Mockito.when(facade.findByAccountId(1L)).thenReturn(List.of());

        mockMvc.perform(get("/scheduled-payments/account/{id}", 1L))
                .andExpect(status().isOk());
    }
}
