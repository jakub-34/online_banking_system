package cz.muni.fi.pa165.banking.account.integration.dto;

import cz.muni.fi.pa165.banking.account.data.model.BankAccount;

import java.math.BigDecimal;

public class AccountOperationResponse {

    private boolean success;
    private String errorMessage;
    private Long accountId;
    private String status;
    private String currencyCode;
    private BigDecimal balance;

    public static AccountOperationResponse success(BankAccount account) {
        AccountOperationResponse response = new AccountOperationResponse();
        response.setSuccess(true);
        response.setAccountId(account.getId());
        response.setStatus(account.getStatus().name());
        response.setCurrencyCode(account.getCurrencyCode());
        response.setBalance(account.getBalance());
        return response;
    }

    public static AccountOperationResponse error(String message) {
        AccountOperationResponse response = new AccountOperationResponse();
        response.setSuccess(false);
        response.setErrorMessage(message);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}
