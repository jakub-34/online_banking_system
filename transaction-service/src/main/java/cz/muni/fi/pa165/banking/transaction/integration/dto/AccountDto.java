package cz.muni.fi.pa165.banking.transaction.integration.dto;

import java.math.BigDecimal;

public class AccountDto {
    private Long id;
    private String accountNumber;
    private BigDecimal balance;
    private String currencyCode; // Will be mapped from enum or string
    private String status; // ACTIVE, FROZEN, CLOSED

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

