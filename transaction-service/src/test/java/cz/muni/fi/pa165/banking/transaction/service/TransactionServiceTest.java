package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.metrics.TransactionMetricsService;
import cz.muni.fi.pa165.banking.transaction.util.TestDataFactory;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountClient accountClient;

    @Mock
    private CurrencyClient currencyClient;

    @Mock
    private AuditLogMessageProducer auditLogMessageProducer;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private TransactionMetricsService metrics;

    @InjectMocks
    private TransactionService transactionService;

    private AccountDto sourceAccount;
    private AccountDto destAccount;

    @BeforeEach
    void setUp() {
        sourceAccount = TestDataFactory.createAccountDto(1L, "CZK", new BigDecimal("1000"), "ACTIVE");
        destAccount = TestDataFactory.createAccountDto(2L, "CZK", new BigDecimal("500"), "ACTIVE");
    }

    @Test
    void createDeposit_success() {
        when(accountClient.getAccount(1L)).thenReturn(sourceAccount);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            t.setId(100L);
            return t;
        });

        Transaction result = transactionService.createDeposit(1L, new BigDecimal("200"));

        assertNotNull(result);
        assertEquals(TransactionType.DEPOSIT, result.getType());
        assertEquals(new BigDecimal("200"), result.getAmount());
        assertEquals("CZK", result.getCurrency());
        verify(accountClient).credit(1L, new BigDecimal("200"));
        verify(transactionRepository).save(any(Transaction.class));
        verify(auditLogMessageProducer).sendAuditLog(any(AuditLogDto.class));
    }

    @Test
    void createWithdraw_success() {
        when(accountClient.getAccount(1L)).thenReturn(sourceAccount);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            t.setId(100L);
            return t;
        });

        Transaction result = transactionService.createWithdraw(1L, new BigDecimal("200"));

        assertNotNull(result);
        assertEquals(TransactionType.WITHDRAWAL, result.getType());
        assertEquals(new BigDecimal("200"), result.getAmount());
        verify(accountClient).debit(1L, new BigDecimal("200"));
        verify(transactionRepository).save(any(Transaction.class));
        verify(auditLogMessageProducer).sendAuditLog(any(AuditLogDto.class));
    }

    @Test
    void createTransfer_sameCurrency_success() {
        when(accountClient.getAccount(1L)).thenReturn(sourceAccount);
        when(accountClient.getAccount(2L)).thenReturn(destAccount);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);

        Transaction result = transactionService.createTransfer(1L, 2L, TestDataFactory.AMOUNT_100);

        assertEquals(TransactionType.TRANSFER, result.getType());
        assertEquals(TestDataFactory.AMOUNT_100, result.getAmount());
        assertEquals(TestDataFactory.AMOUNT_100, result.getConvertedAmount());
        assertEquals(BigDecimal.ONE, result.getExchangeRate());
        
        verify(accountClient).debit(1L, TestDataFactory.AMOUNT_100);
        verify(accountClient).credit(2L, TestDataFactory.AMOUNT_100);
        verify(auditLogMessageProducer).sendAuditLog(any(AuditLogDto.class));
    }
    
    @Test
    void createTransfer_diffCurrency_success() {
        destAccount.setCurrencyCode("EUR");
        BigDecimal exchangeRate = new BigDecimal("0.04"); 
        BigDecimal convertedAmount = TestDataFactory.AMOUNT_100.multiply(exchangeRate);

        when(accountClient.getAccount(1L)).thenReturn(sourceAccount);
        when(accountClient.getAccount(2L)).thenReturn(destAccount);
        when(currencyClient.getExchangeRate("CZK", "EUR")).thenReturn(exchangeRate);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);

        Transaction result = transactionService.createTransfer(1L, 2L, TestDataFactory.AMOUNT_100);

        assertEquals(TransactionType.TRANSFER, result.getType());
        assertEquals(TestDataFactory.AMOUNT_100, result.getAmount());
        assertEquals(0, result.getConvertedAmount().compareTo(convertedAmount));
        assertEquals(exchangeRate, result.getExchangeRate());
        
        verify(accountClient).debit(1L, TestDataFactory.AMOUNT_100);
        verify(accountClient).credit(2L, convertedAmount);
        verify(auditLogMessageProducer).sendAuditLog(any(AuditLogDto.class));
    }

    @Test
    void createTransfer_sameSourceAndDestination_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionService.createTransfer(1L, 1L, TestDataFactory.AMOUNT_100));

        assertEquals("Source and destination accounts must be different", ex.getMessage());
        verifyNoInteractions(accountClient, currencyClient, transactionRepository, auditLogMessageProducer);
    }

    @Test
    void findById_success() {
        Transaction transaction = TestDataFactory.createDepositTransaction();
        when(transactionRepository.findById(100L)).thenReturn(Optional.of(transaction));

        Transaction result = transactionService.findById(100L);

        assertNotNull(result);
        assertEquals(100L, result.getId());
    }

    @Test
    void findById_notFound_throwsException() {
        when(transactionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException.class,
                () -> transactionService.findById(999L));
    }

    @Test
    void getTransactionsForAccount_returnsSortedList() {
        Transaction t1 = TestDataFactory.createDepositTransaction(); // Newer (now)
        Transaction t2 = TestDataFactory.createDepositTransaction(); 
        t2.setId(99L);
        t2.setTimestamp(java.time.LocalDateTime.now().minusDays(1)); // Older

        when(transactionRepository.findBySourceAccountIdOrderByTimestampDesc(1L)).thenReturn(List.of());
        when(transactionRepository.findByDestinationAccountIdOrderByTimestampDesc(1L)).thenReturn(List.of(t1, t2));

        List<Transaction> result = transactionService.getTransactionsForAccount(1L);

        assertEquals(2, result.size());
        assertEquals(100L, result.get(0).getId()); 
        assertEquals(99L, result.get(1).getId());
    }
    
    @Test
    void getTransactionsForAccount_empty_returnsEmptyList() {
        when(transactionRepository.findBySourceAccountIdOrderByTimestampDesc(1L)).thenReturn(Collections.emptyList());
        when(transactionRepository.findByDestinationAccountIdOrderByTimestampDesc(1L)).thenReturn(Collections.emptyList());

        List<Transaction> result = transactionService.getTransactionsForAccount(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void createDeposit_success_incrementsDepositCounter() {
        when(accountClient.getAccount(1L)).thenReturn(sourceAccount);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            t.setId(100L);
            return t;
        });

        transactionService.createDeposit(1L, new BigDecimal("100"));

        verify(metrics).depositPerformed();
        verify(metrics, never()).transactionFailed();
    }

    @Test
    void createTransfer_clientFails_incrementsFailureCounter() {
        when(accountClient.getAccount(1L)).thenReturn(sourceAccount);
        when(accountClient.getAccount(2L)).thenReturn(destAccount);
        doThrow(new IllegalStateException("Account JMS call failed"))
                .when(accountClient).debit(eq(1L), any(BigDecimal.class));

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                transactionService.createTransfer(1L, 2L, TestDataFactory.AMOUNT_100))
                .isInstanceOf(IllegalStateException.class);

        verify(metrics).transactionFailed();
        verify(metrics, never()).transferPerformed();
    }
}
