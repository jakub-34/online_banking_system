package cz.muni.fi.pa165.banking.currency.integration.dto;

import java.math.BigDecimal;

public class CurrencyOperationResponse {

    private String operation;
    private String fromCurrencyCode;
    private String toCurrencyCode;
    private BigDecimal rate;
    private BigDecimal convertedAmount;
    private boolean success;
    private String errorMessage;

    public static CurrencyOperationResponse error(String errorMessage) {
        CurrencyOperationResponse response = new CurrencyOperationResponse();
        response.success = false;
        response.errorMessage = errorMessage;
        return response;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getFromCurrencyCode() {
        return fromCurrencyCode;
    }

    public void setFromCurrencyCode(String fromCurrencyCode) {
        this.fromCurrencyCode = fromCurrencyCode;
    }

    public String getToCurrencyCode() {
        return toCurrencyCode;
    }

    public void setToCurrencyCode(String toCurrencyCode) {
        this.toCurrencyCode = toCurrencyCode;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    public BigDecimal getConvertedAmount() {
        return convertedAmount;
    }

    public void setConvertedAmount(BigDecimal convertedAmount) {
        this.convertedAmount = convertedAmount;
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
}
