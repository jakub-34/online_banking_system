package cz.muni.fi.pa165.banking.transaction.util;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import cz.muni.fi.pa165.banking.transaction.integration.dto.ExchangeRateDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class TestDataFactory {

    public static final Long SOURCE_ACCOUNT_ID = 1L;
    public static final Long DESTINATION_ACCOUNT_ID = 2L;
    public static final String CURRENCY_CZK = "CZK";
    public static final String CURRENCY_EUR = "EUR";
    public static final BigDecimal AMOUNT_1000 = new BigDecimal("1000");
    public static final BigDecimal AMOUNT_100 = new BigDecimal("100");
    public static final BigDecimal EXCHANGE_RATE_CZK_TO_EUR = new BigDecimal("0.04");

    // Integration DTOs

    public static AccountDto createAccountDto(Long id, String currency, BigDecimal balance, String status) {
        AccountDto account = new AccountDto();
        account.setId(id);
        account.setAccountNumber("ACC-" + id);
        account.setCurrencyCode(currency);
        account.setBalance(balance);
        account.setStatus(status);
        return account;
    }

    public static ExchangeRateDto createExchangeRateDto(String from, String to, BigDecimal rate) {
        ExchangeRateDto dto = new ExchangeRateDto();
        dto.setFromCurrencyCode(from);
        dto.setToCurrencyCode(to);
        dto.setRate(rate);
        return dto;
    }

    // Entity Factories

    public static Transaction createDepositTransaction() {
        Transaction t = new Transaction();
        t.setId(100L);
        t.setType(TransactionType.DEPOSIT);
        t.setDestinationAccountId(SOURCE_ACCOUNT_ID);
        t.setAmount(AMOUNT_1000);
        t.setCurrency(CURRENCY_CZK);
        t.setConvertedAmount(AMOUNT_1000);
        t.setExchangeRate(BigDecimal.ONE);
        t.setStatus(TransactionStatus.COMPLETED);
        t.setTimestamp(LocalDateTime.now());
        return t;
    }

    public static Transaction createWithdrawTransaction() {
        Transaction t = new Transaction();
        t.setId(101L);
        t.setType(TransactionType.WITHDRAWAL);
        t.setSourceAccountId(SOURCE_ACCOUNT_ID);
        t.setAmount(AMOUNT_100);
        t.setCurrency(CURRENCY_CZK);
        t.setConvertedAmount(AMOUNT_100);
        t.setExchangeRate(BigDecimal.ONE);
        t.setStatus(TransactionStatus.COMPLETED);
        t.setTimestamp(LocalDateTime.now());
        return t;
    }

    public static Transaction createTransferTransaction() {
        Transaction t = new Transaction();
        t.setId(102L);
        t.setType(TransactionType.TRANSFER);
        t.setSourceAccountId(SOURCE_ACCOUNT_ID);
        t.setDestinationAccountId(DESTINATION_ACCOUNT_ID);
        t.setAmount(AMOUNT_100);
        t.setCurrency(CURRENCY_CZK);
        t.setConvertedAmount(AMOUNT_100);
        t.setExchangeRate(BigDecimal.ONE);
        t.setStatus(TransactionStatus.COMPLETED);
        t.setTimestamp(LocalDateTime.now());
        return t;
    }

    public static ScheduledPayment createScheduledPayment() {
        ScheduledPayment sp = new ScheduledPayment();
        sp.setId(200L);
        sp.setSourceAccountId(SOURCE_ACCOUNT_ID);
        sp.setDestinationAccountId(DESTINATION_ACCOUNT_ID);
        sp.setAmount(AMOUNT_100);
        sp.setRecurrence(Recurrence.MONTHLY);
        sp.setStatus(ScheduledPaymentStatus.ACTIVE);
        sp.setCreatedAt(LocalDateTime.now());
        sp.setNextExecutionDate(LocalDate.now().plusMonths(1));
        sp.setFailureCount(0);
        return sp;
    }

    // API DTO Factories

    public static DepositRequestDto createDepositRequestDto() {
        DepositRequestDto dto = new DepositRequestDto();
        dto.setAccountId(SOURCE_ACCOUNT_ID);
        dto.setAmount(AMOUNT_1000);
        return dto;
    }

    public static WithdrawRequestDto createWithdrawRequestDto() {
        WithdrawRequestDto dto = new WithdrawRequestDto();
        dto.setAccountId(SOURCE_ACCOUNT_ID);
        dto.setAmount(AMOUNT_100);
        return dto;
    }

    public static TransferRequestDto createTransferRequestDto() {
        TransferRequestDto dto = new TransferRequestDto();
        dto.setSourceAccountId(SOURCE_ACCOUNT_ID);
        dto.setDestinationAccountId(DESTINATION_ACCOUNT_ID);
        dto.setAmount(AMOUNT_100);
        return dto;
    }

    public static ScheduledPaymentCreateDto createScheduledPaymentCreateDto() {
        ScheduledPaymentCreateDto dto = new ScheduledPaymentCreateDto();
        dto.setSourceAccountId(SOURCE_ACCOUNT_ID);
        dto.setDestinationAccountId(DESTINATION_ACCOUNT_ID);
        dto.setAmount(AMOUNT_100);
        dto.setRecurrence(Recurrence.MONTHLY);
        dto.setStartDate(LocalDate.now().plusMonths(1));
        return dto;
    }
    
    public static TransactionDetailedViewDto createTransactionDetailedViewDto() {
        TransactionDetailedViewDto dto = new TransactionDetailedViewDto();
        dto.setId(100L);
        dto.setType(TransactionType.DEPOSIT);
        dto.setSourceAccountId(null);
        dto.setDestinationAccountId(SOURCE_ACCOUNT_ID);
        dto.setAmount(AMOUNT_1000);
        dto.setCurrency(CURRENCY_CZK);
        dto.setTimestamp(LocalDateTime.now());
        dto.setStatus(TransactionStatus.COMPLETED);
        return dto;
    }

    public static ScheduledPaymentDetailedViewDto createScheduledPaymentDetailedViewDto() {
        ScheduledPaymentDetailedViewDto dto = new ScheduledPaymentDetailedViewDto();
        dto.setId(200L);
        dto.setSourceAccountId(SOURCE_ACCOUNT_ID);
        dto.setDestinationAccountId(DESTINATION_ACCOUNT_ID);
        dto.setAmount(AMOUNT_100);
        dto.setRecurrence(Recurrence.MONTHLY);
        dto.setStatus(ScheduledPaymentStatus.ACTIVE);
        dto.setNextExecutionDate(LocalDate.now().plusMonths(1));
        return dto;
    }
}


