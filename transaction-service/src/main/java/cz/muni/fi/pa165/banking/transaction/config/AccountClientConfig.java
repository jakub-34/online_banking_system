package cz.muni.fi.pa165.banking.transaction.config;

import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class AccountClientConfig {

    @Bean
    public AccountClient accountClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.account.url:http://localhost:8081/api/v1}") String accountServiceUrl) {
        RestClient restClient = restClientBuilder
                .baseUrl(accountServiceUrl)
                .build();

        RestClientAdapter adapter = RestClientAdapter.create(restClient);
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();

        return factory.createClient(AccountClient.class);
    }
}

