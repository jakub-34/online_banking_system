package cz.muni.fi.pa165.banking.transaction.integration;

import java.math.BigDecimal;

public interface CurrencyClient {

    BigDecimal findExchangeRate(String from, String to);

    default BigDecimal getExchangeRate(String from, String to) {
        if (from.equals(to)) {
            return BigDecimal.ONE;
        }

        BigDecimal rate = findExchangeRate(from, to);
        if (rate == null) {
            throw new IllegalStateException("Could not fetch exchange rate from " + from + " to " + to);
        }
        return rate;
    }
}
