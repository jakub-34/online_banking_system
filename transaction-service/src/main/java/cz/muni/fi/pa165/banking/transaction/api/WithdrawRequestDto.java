package cz.muni.fi.pa165.banking.transaction.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public class WithdrawRequestDto {

    @Schema(description = "ID of the account to withdraw from", example = "1")
    @NotNull
    private Long accountId;

    @Schema(description = "Amount to withdraw", example = "100.00")
    @NotNull
    @Positive
    private BigDecimal amount;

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
