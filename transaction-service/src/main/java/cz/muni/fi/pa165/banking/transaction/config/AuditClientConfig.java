package cz.muni.fi.pa165.banking.transaction.config;

import cz.muni.fi.pa165.banking.transaction.integration.AuditClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class AuditClientConfig {

    @Bean
    public AuditClient auditClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.audit.url}") String auditServiceUrl) {
        RestClient restClient = restClientBuilder
                .baseUrl(auditServiceUrl)
                .build();

        RestClientAdapter adapter = RestClientAdapter.create(restClient);
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();

        return factory.createClient(AuditClient.class);
    }
}

