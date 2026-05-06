package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import cz.muni.fi.pa165.banking.transaction.api.DepositRequestDto;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.rest.TransactionRestController;
import cz.muni.fi.pa165.banking.transaction.util.TestSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class TransactionPersistenceIntegrationIT {

    @Autowired
    private TransactionRestController transactionRestController;

    @Autowired
    private TransactionRepository transactionRepository;

    @MockitoBean
    private AccountClient accountClient;

    @MockitoBean
    private CurrencyClient currencyClient;

    @MockitoBean
    private AuditLogMessageProducer auditLogMessageProducer;

    @Test
    void depositEndpoint_persistsTransaction() {
        AccountDto accountDto = new AccountDto();
        accountDto.setId(1L);
        accountDto.setCurrencyCode("CZK");
        accountDto.setStatus("ACTIVE");

        DepositRequestDto request = new DepositRequestDto();
        request.setAccountId(1L);
        request.setAmount(new BigDecimal("150.00"));

        when(accountClient.getAccount(1L)).thenReturn(accountDto);
        doNothing().when(accountClient).credit(1L, new BigDecimal("150.00"));

        var response = transactionRestController.deposit(request);

        assertEquals(201, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(TransactionType.DEPOSIT.name(), response.getBody().getType().name());

        Transaction transaction = transactionRepository.findById(response.getBody().getId()).orElseThrow();
        assertNotNull(transaction.getId());
        assertEquals(TransactionType.DEPOSIT, transaction.getType());
        assertEquals(0, new BigDecimal("150.00").compareTo(transaction.getAmount()));
        assertEquals("CZK", transaction.getCurrency());
    }
}
