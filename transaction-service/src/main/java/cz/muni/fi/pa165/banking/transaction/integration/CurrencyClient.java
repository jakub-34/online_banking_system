package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.ExchangeRateDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

@Component
public class CurrencyClient {

    private final RestClient restClient;
    private final String currencyServiceUrl;

    public CurrencyClient(RestClient restClient, @Value("${services.currency.url:http://localhost:8083}") String currencyServiceUrl) {
        this.restClient = restClient;
        this.currencyServiceUrl = currencyServiceUrl;
    }

    public BigDecimal getExchangeRate(String from, String to) {
        if (from.equals(to)) {
            return BigDecimal.ONE;
        }
        ExchangeRateDto response = restClient.get()
                .uri(currencyServiceUrl + "/exchange-rates?from={from}&to={to}", from, to)
                .retrieve()
                .body(ExchangeRateDto.class);
        
        if (response == null || response.getRate() == null) {
            throw new RuntimeException("Could not fetch exchange rate from " + from + " to " + to);
        }
        return response.getRate();
    }
}

