package cz.muni.fi.pa165.banking.account.integration;

import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.exceptions.InsufficientFundsException;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.integration.dto.AccountOperationResponse;
import cz.muni.fi.pa165.banking.account.service.BankAccountService;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class AccountOperationsListenerTest {

    @Mock
    private BankAccountService bankAccountService;

    private AccountOperationsListener listener;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        listener = new AccountOperationsListener(bankAccountService, objectMapper);
    }

    @Test
    void handleAccountOperation_getAccount_returnsAccountDetails() throws Exception {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountService.findById(TestDataFactory.ACCOUNT_ID)).thenReturn(account);

        String request = """
                {"operation": "GET_ACCOUNT", "account_id": 1}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getAccountId()).isEqualTo(TestDataFactory.ACCOUNT_ID);
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.getCurrencyCode()).isEqualTo("CZK");
        assertThat(response.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(response.getErrorMessage()).isNull();
    }

    @Test
    void handleAccountOperation_getAccount_notFound_returnsError() throws Exception {
        Mockito.when(bankAccountService.findById(99L))
                .thenThrow(new ResourceNotFoundException("Bank account not found with id: 99"));

        String request = """
                {"operation": "GET_ACCOUNT", "account_id": 99}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Bank account not found with id: 99");
    }

    @Test
    void handleAccountOperation_credit_returnsUpdatedBalance() throws Exception {
        BankAccount account = TestDataFactory.bankAccountEntity();
        account.setBalance(BigDecimal.valueOf(1500));
        Mockito.when(bankAccountService.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500)))
                .thenReturn(account);

        String request = """
                {"operation": "CREDIT", "account_id": 1, "amount": 500}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1500));
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void handleAccountOperation_credit_nonActiveAccount_returnsError() throws Exception {
        Mockito.when(bankAccountService.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500)))
                .thenThrow(new IllegalArgumentException("Only ACTIVE accounts can be credited. Current status: FROZEN"));

        String request = """
                {"operation": "CREDIT", "account_id": 1, "amount": 500}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Only ACTIVE accounts can be credited");
    }

    @Test
    void handleAccountOperation_debit_returnsUpdatedBalance() throws Exception {
        BankAccount account = TestDataFactory.bankAccountEntity();
        account.setBalance(BigDecimal.valueOf(800));
        Mockito.when(bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200)))
                .thenReturn(account);

        String request = """
                {"operation": "DEBIT", "account_id": 1, "amount": 200}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(800));
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void handleAccountOperation_debit_insufficientFunds_returnsError() throws Exception {
        Mockito.when(bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(5000)))
                .thenThrow(new InsufficientFundsException("Insufficient funds. Available: 1000, requested: 5000"));

        String request = """
                {"operation": "DEBIT", "account_id": 1, "amount": 5000}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Insufficient funds");
    }

    @Test
    void handleAccountOperation_debit_nonActiveAccount_returnsError() throws Exception {
        Mockito.when(bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200)))
                .thenThrow(new IllegalArgumentException("Only ACTIVE accounts can be debited. Current status: FROZEN"));

        String request = """
                {"operation": "DEBIT", "account_id": 1, "amount": 200}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Only ACTIVE accounts can be debited");
    }

    @Test
    void handleAccountOperation_unknownOperation_returnsError() throws Exception {
        String request = """
                {"operation": "TRANSFER", "account_id": 1}
                """;

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).isNotBlank();
    }

    @Test
    void handleAccountOperation_malformedJson_returnsError() throws Exception {
        String request = "not valid json";

        String responseJson = listener.handleAccountOperation(request);
        AccountOperationResponse response = objectMapper.readValue(responseJson, AccountOperationResponse.class);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorMessage()).contains("Internal error");
    }
}
