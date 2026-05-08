package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.TransactionDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.facade.TransactionFacade;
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

@WebMvcTest(controllers = {TransactionRestController.class})
@AutoConfigureMockMvc(addFilters = false)
class TransactionRestControllerWebMvcTest {

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionFacade transactionFacade;

    @Test
    void deposit_validBody_returnsCreated() throws Exception {
        TransactionDetailedViewDto dto = TestDataFactory.createTransactionDetailedViewDto();
        Mockito.when(transactionFacade.createDeposit(Mockito.any())).thenReturn(dto);

        String body = JSON.writeValueAsString(TestDataFactory.createDepositRequestDto());

        mockMvc.perform(post("/transactions/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void deposit_missingAccountId_returnsBadRequest() throws Exception {
        String body = """
                {"amount": 100.00}
                """;

        mockMvc.perform(post("/transactions/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deposit_negativeAmount_returnsBadRequest() throws Exception {
        String body = """
                {"account_id": 1, "amount": -10.00}
                """;

        mockMvc.perform(post("/transactions/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void withdraw_validBody_returnsCreated() throws Exception {
        TransactionDetailedViewDto dto = TestDataFactory.createTransactionDetailedViewDto();
        Mockito.when(transactionFacade.createWithdraw(Mockito.any())).thenReturn(dto);

        String body = JSON.writeValueAsString(TestDataFactory.createWithdrawRequestDto());

        mockMvc.perform(post("/transactions/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void transfer_validBody_returnsCreated() throws Exception {
        TransactionDetailedViewDto dto = TestDataFactory.createTransactionDetailedViewDto();
        Mockito.when(transactionFacade.createTransfer(Mockito.any())).thenReturn(dto);

        String body = JSON.writeValueAsString(TestDataFactory.createTransferRequestDto());

        mockMvc.perform(post("/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void getTransaction_existing_returnsOk() throws Exception {
        Mockito.when(transactionFacade.findById(100L))
                .thenReturn(TestDataFactory.createTransactionDetailedViewDto());

        mockMvc.perform(get("/transactions/{id}", 100L))
                .andExpect(status().isOk());
    }

    @Test
    void getTransaction_notFound_returnsNotFound() throws Exception {
        Mockito.when(transactionFacade.findById(99L))
                .thenThrow(new ResourceNotFoundException("Transaction not found with id: 99"));

        mockMvc.perform(get("/transactions/{id}", 99L))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTransactionsForAccount_returnsOk() throws Exception {
        Mockito.when(transactionFacade.getTransactionsForAccount(1L)).thenReturn(List.of());

        mockMvc.perform(get("/transactions/account/{id}", 1L))
                .andExpect(status().isOk());
    }
}
