package cz.muni.fi.pa165.banking.account.integration.dto;

import java.math.BigDecimal;

public class AccountOperationRequest {

    private String operation;
    private Long accountId;
    private BigDecimal amount;

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
