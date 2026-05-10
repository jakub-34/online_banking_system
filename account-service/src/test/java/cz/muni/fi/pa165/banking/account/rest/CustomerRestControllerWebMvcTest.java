package cz.muni.fi.pa165.banking.account.rest;

import cz.muni.fi.pa165.banking.account.api.CustomerDetailedViewDto;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.facade.CustomerFacade;
import cz.muni.fi.pa165.banking.account.rest.exceptionhandling.ApiError;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {CustomerRestController.class})
@AutoConfigureMockMvc(addFilters = false)
class CustomerRestControllerWebMvcTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerFacade customerFacade;

    @Test
    void findById_customerFound_returnsOk() throws Exception {
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        Mockito.when(customerFacade.findById(TestDataFactory.CUSTOMER_ID)).thenReturn(expectedDto);

        String responseJson = mockMvc.perform(get("/customers/{id}", TestDataFactory.CUSTOMER_ID)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        CustomerDetailedViewDto response = JSON_MAPPER.readValue(responseJson, CustomerDetailedViewDto.class);
        assertThat(response.getEmail()).isEqualTo(TestDataFactory.CUSTOMER_EMAIL);
    }

    @Test
    void findById_customerNotFound_returnsNotFound() throws Exception {
        Mockito.when(customerFacade.findById(99L))
                .thenThrow(new ResourceNotFoundException("Customer not found with id: 99"));

        String responseJson = mockMvc.perform(get("/customers/{id}", 99L)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        ApiError apiError = JSON_MAPPER.readValue(responseJson, ApiError.class);
        assertThat(apiError.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(apiError.getMessage()).contains("Customer not found");
    }

    @Test
    void findAll_customersExist_returnsOk() throws Exception {
        Mockito.when(customerFacade.findAll())
                .thenReturn(List.of(TestDataFactory.customerBasicViewDto()));

        mockMvc.perform(get("/customers")
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isOk());
    }

    @Test
    void createCustomer_validDto_returnsCreated() throws Exception {
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        Mockito.when(customerFacade.createCustomer(Mockito.any())).thenReturn(expectedDto);

        String requestBody = JSON_MAPPER.writeValueAsString(TestDataFactory.customerCreateDto());

        String responseJson = mockMvc.perform(post("/customers")
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(requestBody)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        CustomerDetailedViewDto response = JSON_MAPPER.readValue(responseJson, CustomerDetailedViewDto.class);
        assertThat(response.getEmail()).isEqualTo(TestDataFactory.CUSTOMER_EMAIL);
    }

    @Test
    void createCustomer_invalidDto_returnsBadRequest() throws Exception {
        String invalidBody = """
                {
                    "first_name": "",
                    "last_name": "",
                    "email": "not-an-email"
                }
                """;

        mockMvc.perform(post("/customers")
                        .contentType(MediaType.APPLICATION_JSON_VALUE)
                        .content(invalidBody)
                        .accept(MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isBadRequest());
    }
}
