package cz.muni.fi.pa165.banking.account.util;

import cz.muni.fi.pa165.banking.account.api.*;
import cz.muni.fi.pa165.banking.account.data.enums.AccountStatus;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class TestDataFactory {

    public static final Long CUSTOMER_ID = 1L;
    public static final String CUSTOMER_EMAIL = "john.doe@example.com";
    public static final Long ACCOUNT_ID = 1L;
    public static final String ACCOUNT_NUMBER = "ACC-12345678";

    public static Customer customerEntity() {
        Customer customer = new Customer("John", "Doe", CUSTOMER_EMAIL);
        customer.setId(CUSTOMER_ID);
        customer.setDateOfBirth(LocalDate.of(1990, 1, 15));
        customer.setPhone("+420 777 123 456");
        customer.setAddress("Brno, Czech Republic");
        customer.setPreferredCurrency("CZK");
        return customer;
    }

    public static BankAccount bankAccountEntity() {
        BankAccount account = new BankAccount();
        account.setId(ACCOUNT_ID);
        account.setAccountNumber(ACCOUNT_NUMBER);
        account.setCurrencyCode("CZK");
        account.setBalance(BigDecimal.valueOf(1000));
        account.setStatus(AccountStatus.ACTIVE);
        account.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        account.setCustomer(customerEntity());
        return account;
    }

    public static BankAccount bankAccountEntityWithZeroBalance() {
        BankAccount account = bankAccountEntity();
        account.setBalance(BigDecimal.ZERO);
        return account;
    }

    public static BankAccount frozenBankAccountEntity() {
        BankAccount account = bankAccountEntity();
        account.setStatus(AccountStatus.FROZEN);
        return account;
    }

    public static CustomerCreateDto customerCreateDto() {
        CustomerCreateDto dto = new CustomerCreateDto();
        dto.setFirstName("John");
        dto.setLastName("Doe");
        dto.setEmail(CUSTOMER_EMAIL);
        dto.setDateOfBirth(LocalDate.of(1990, 1, 15));
        dto.setPhone("+420 777 123 456");
        dto.setAddress("Brno, Czech Republic");
        dto.setPreferredCurrency("CZK");
        return dto;
    }

    public static CustomerBasicViewDto customerBasicViewDto() {
        CustomerBasicViewDto dto = new CustomerBasicViewDto();
        dto.setId(CUSTOMER_ID);
        dto.setFirstName("John");
        dto.setLastName("Doe");
        dto.setEmail(CUSTOMER_EMAIL);
        return dto;
    }

    public static CustomerDetailedViewDto customerDetailedViewDto() {
        CustomerDetailedViewDto dto = new CustomerDetailedViewDto();
        dto.setId(CUSTOMER_ID);
        dto.setFirstName("John");
        dto.setLastName("Doe");
        dto.setEmail(CUSTOMER_EMAIL);
        dto.setDateOfBirth(LocalDate.of(1990, 1, 15));
        dto.setPhone("+420 777 123 456");
        dto.setAddress("Brno, Czech Republic");
        dto.setAccounts(List.of(bankAccountBasicViewDto()));
        return dto;
    }

    public static BankAccountBasicViewDto bankAccountBasicViewDto() {
        BankAccountBasicViewDto dto = new BankAccountBasicViewDto();
        dto.setId(ACCOUNT_ID);
        dto.setAccountNumber(ACCOUNT_NUMBER);
        dto.setCurrencyCode("CZK");
        dto.setBalance(BigDecimal.valueOf(1000));
        dto.setStatus(AccountStatus.ACTIVE);
        return dto;
    }

    public static BankAccountDetailedViewDto bankAccountDetailedViewDto() {
        BankAccountDetailedViewDto dto = new BankAccountDetailedViewDto();
        dto.setId(ACCOUNT_ID);
        dto.setAccountNumber(ACCOUNT_NUMBER);
        dto.setCurrencyCode("CZK");
        dto.setBalance(BigDecimal.valueOf(1000));
        dto.setStatus(AccountStatus.ACTIVE);
        dto.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        dto.setCustomerId(CUSTOMER_ID);
        return dto;
    }
}
