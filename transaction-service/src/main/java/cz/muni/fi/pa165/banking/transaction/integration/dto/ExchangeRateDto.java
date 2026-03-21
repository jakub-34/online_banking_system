package cz.muni.fi.pa165.banking.transaction.integration.dto;

import java.math.BigDecimal;

public class ExchangeRateDto {
    private BigDecimal rate;
    private String fromCurrency;
    private String toCurrency;

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    public String getFromCurrency() {
        return fromCurrency;
    }

    public void setFromCurrency(String fromCurrency) {
        this.fromCurrency = fromCurrency;
    }

    public String getToCurrency() {
        return toCurrency;
    }

    public void setToCurrency(String toCurrency) {
        this.toCurrency = toCurrency;
    }
}

