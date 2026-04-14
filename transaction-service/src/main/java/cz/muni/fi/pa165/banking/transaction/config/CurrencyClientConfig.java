package cz.muni.fi.pa165.banking.transaction.config;

import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class CurrencyClientConfig {

    @Bean
    public CurrencyClient currencyClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.currency.url:http://localhost:8083/api/v1}") String currencyServiceUrl) {
        RestClient restClient = restClientBuilder
                .baseUrl(currencyServiceUrl)
                .build();

        RestClientAdapter adapter = RestClientAdapter.create(restClient);
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();

        return factory.createClient(CurrencyClient.class);
    }
}

