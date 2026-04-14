package cz.muni.fi.pa165.banking.transaction.api;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ScheduledPaymentCreateDto {

    @Schema(description = "ID of the source account", example = "1")
    @NotNull
    private Long sourceAccountId;

    @Schema(description = "ID of the destination account", example = "2")
    @NotNull
    private Long destinationAccountId;

    @Schema(description = "Amount to transfer periodically", example = "50.00")
    @NotNull
    @Positive
    private BigDecimal amount;

    @Schema(description = "Recurrence interval (DAILY, WEEKLY, MONTHLY)", example = "MONTHLY")
    @NotNull
    private Recurrence recurrence;

    @Schema(description = "Date of the first payment execution", example = "2024-01-01")
    @NotNull
    @FutureOrPresent
    private LocalDate startDate;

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

    public Recurrence getRecurrence() {
        return recurrence;
    }

    public void setRecurrence(Recurrence recurrence) {
        this.recurrence = recurrence;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }
}
