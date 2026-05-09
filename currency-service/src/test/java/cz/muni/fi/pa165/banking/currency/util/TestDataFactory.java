package cz.muni.fi.pa165.banking.currency.util;

import cz.muni.fi.pa165.banking.currency.api.*;
import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Helper class to create test data for unit tests.
 */
public class TestDataFactory {

    public static final Long CURRENCY_CZK_ID = 1L;
    public static final Long CURRENCY_EUR_ID = 2L;
    public static final Long RATE_ID = 1L;

    // --- Entities ---

    public static Currency currencyCzk() {
        Currency c = new Currency("CZK", "Czech Koruna", "Kč");
        c.setId(CURRENCY_CZK_ID);
        return c;
    }

    public static Currency currencyEur() {
        Currency c = new Currency("EUR", "Euro", "€");
        c.setId(CURRENCY_EUR_ID);
        return c;
    }

    public static ExchangeRate exchangeRateCzkToEur() {
        ExchangeRate rate = new ExchangeRate();
        rate.setId(RATE_ID);
        rate.setFromCurrency(currencyCzk());
        rate.setToCurrency(currencyEur());
        rate.setRate(new BigDecimal("0.04"));
        rate.setFetchedAt(LocalDateTime.of(2026, 3, 24, 12, 0));
        return rate;
    }

    // --- DTOs ---

    public static CurrencyCreateDto currencyCreateDtoCzk() {
        CurrencyCreateDto dto = new CurrencyCreateDto();
        dto.setCode("CZK");
        dto.setName("Czech Koruna");
        dto.setSymbol("Kč");
        return dto;
    }

    public static CurrencyDto currencyDtoCzk() {
        CurrencyDto dto = new CurrencyDto();
        dto.setId(CURRENCY_CZK_ID);
        dto.setCode("CZK");
        dto.setName("Czech Koruna");
        dto.setSymbol("Kč");
        return dto;
    }

    public static ExchangeRateCreateDto exchangeRateCreateDto() {
        ExchangeRateCreateDto dto = new ExchangeRateCreateDto();
        dto.setFromCurrencyCode("CZK");
        dto.setToCurrencyCode("EUR");
        dto.setRate(new BigDecimal("0.04"));
        return dto;
    }

    public static ExchangeRateDto exchangeRateDto() {
        ExchangeRateDto dto = new ExchangeRateDto();
        dto.setId(RATE_ID);
        dto.setFromCurrencyCode("CZK");
        dto.setToCurrencyCode("EUR");
        dto.setRate(new BigDecimal("0.04"));
        dto.setFetchedAt(LocalDateTime.of(2026, 3, 24, 12, 0));
        return dto;
    }

    public static ConvertRequestDto convertRequestDto() {
        ConvertRequestDto dto = new ConvertRequestDto();
        dto.setFromCurrencyCode("CZK");
        dto.setToCurrencyCode("EUR");
        dto.setAmount(new BigDecimal("1000.00"));
        return dto;
    }
}