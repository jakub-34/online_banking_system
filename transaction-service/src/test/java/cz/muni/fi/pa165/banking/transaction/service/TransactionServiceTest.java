package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountClient accountClient;

    @Mock
    private CurrencyClient currencyClient;

    @InjectMocks
    private TransactionService transactionService;

    private AccountDto accountDto;

    @BeforeEach
    void setUp() {
        accountDto = new AccountDto();
        accountDto.setId(1L);
        accountDto.setCurrencyCode("CZK");
        accountDto.setBalance(new BigDecimal("1000"));
        accountDto.setStatus("ACTIVE");
    }

    @Test
    void createDeposit_success() {
        BigDecimal amount = new BigDecimal("500");
        when(accountClient.getAccount(1L)).thenReturn(accountDto);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);

        Transaction result = transactionService.createDeposit(1L, amount);

        assertNotNull(result);
        assertEquals(TransactionType.DEPOSIT, result.getType());
        assertEquals(amount, result.getAmount());
        assertEquals("CZK", result.getCurrency());
        verify(accountClient).credit(1L, amount);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void createWithdraw_success() {
        BigDecimal amount = new BigDecimal("200");
        when(accountClient.getAccount(1L)).thenReturn(accountDto);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);

        Transaction result = transactionService.createWithdraw(1L, amount);

        assertNotNull(result);
        assertEquals(TransactionType.WITHDRAWAL, result.getType());
        assertEquals(amount, result.getAmount());
        verify(accountClient).debit(1L, amount);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void createTransfer_sameCurrency_success() {
        AccountDto source = accountDto;
        AccountDto dest = new AccountDto();
        dest.setId(2L);
        dest.setCurrencyCode("CZK");

        BigDecimal amount = new BigDecimal("100");

        when(accountClient.getAccount(1L)).thenReturn(source);
        when(accountClient.getAccount(2L)).thenReturn(dest);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);

        Transaction result = transactionService.createTransfer(1L, 2L, amount);

        assertEquals(TransactionType.TRANSFER, result.getType());
        assertEquals(amount, result.getAmount());
        assertEquals(amount, result.getConvertedAmount());
        assertEquals(BigDecimal.ONE, result.getExchangeRate());
        
        verify(accountClient).debit(1L, amount);
        verify(accountClient).credit(2L, amount);
    }
    
    @Test
    void createTransfer_diffCurrency_success() {
        AccountDto source = accountDto; // CZK
        AccountDto dest = new AccountDto();
        dest.setId(2L);
        dest.setCurrencyCode("EUR");

        BigDecimal amount = new BigDecimal("100"); // 100 CZK
        BigDecimal exchangeRate = new BigDecimal("0.04"); // 1 CZK = 0.04 EUR
        BigDecimal convertedAmount = new BigDecimal("4.00");

        when(accountClient.getAccount(1L)).thenReturn(source);
        when(accountClient.getAccount(2L)).thenReturn(dest);
        when(currencyClient.getExchangeRate("CZK", "EUR")).thenReturn(exchangeRate);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArguments()[0]);

        Transaction result = transactionService.createTransfer(1L, 2L, amount);

        assertEquals(TransactionType.TRANSFER, result.getType());
        assertEquals(amount, result.getAmount());
        assertTrue(result.getConvertedAmount().compareTo(convertedAmount) == 0);
        assertEquals(exchangeRate, result.getExchangeRate());
        
        verify(accountClient).debit(1L, amount);
        verify(accountClient).credit(2L, convertedAmount);
    }
}

