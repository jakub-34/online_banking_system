package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.ExchangeRateDto;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;

import java.math.BigDecimal;

public interface CurrencyClient {

    @GetExchange("/exchange-rates")
    ExchangeRateDto findExchangeRate(@RequestParam("from") String from, @RequestParam("to") String to);

    default BigDecimal getExchangeRate(String from, String to) {
        if (from.equals(to)) {
            return BigDecimal.ONE;
        }

        ExchangeRateDto response = findExchangeRate(from, to);

        if (response == null || response.getRate() == null) {
            throw new RuntimeException("Could not fetch exchange rate from " + from + " to " + to);
        }
        return response.getRate();
    }
}

