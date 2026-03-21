package cz.muni.fi.pa165.banking.transaction.api;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ScheduledPaymentCreateDto {

    private Long sourceAccountId;
    private Long destinationAccountId;
    private BigDecimal amount;
    private Recurrence recurrence;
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

