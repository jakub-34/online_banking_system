package cz.muni.fi.pa165.banking.transaction.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public class TransferRequestDto {

    @Schema(description = "ID of the source account", example = "1")
    @NotNull
    private Long sourceAccountId;

    @Schema(description = "ID of the destination account", example = "2")
    @NotNull
    private Long destinationAccountId;

    @Schema(description = "Amount to transfer", example = "100.00")
    @NotNull
    @Positive
    private BigDecimal amount;

    public Long getSourceAccountId() {
        return sourceAccountId;
    }

    public void setSourceAccountId(Long sourceAccountId) {
        this.sourceAccountId = sourceAccountId;
    }

    public Long getDestinationAccountId() {
        return destinationAccountId;
    }

    public void setDestinationAccountId(Long destinationAccountId) {
        this.destinationAccountId = destinationAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
