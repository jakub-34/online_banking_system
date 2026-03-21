package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class AccountClient {

    private final RestClient restClient;
    private final String accountServiceUrl;

    public AccountClient(RestClient restClient, @Value("${services.account.url:http://localhost:8081}") String accountServiceUrl) {
        this.restClient = restClient;
        this.accountServiceUrl = accountServiceUrl;
    }

    public AccountDto getAccount(Long id) {
        return restClient.get()
                .uri(accountServiceUrl + "/accounts/{id}", id)
                .retrieve()
                .body(AccountDto.class);
    }

    public void credit(Long id, BigDecimal amount) {
        restClient.post()
                .uri(accountServiceUrl + "/accounts/{id}/credit", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", amount))
                .retrieve()
                .toBodilessEntity();
    }

    public void debit(Long id, BigDecimal amount) {
        restClient.post()
                .uri(accountServiceUrl + "/accounts/{id}/debit", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", amount))
                .retrieve()
                .toBodilessEntity();
    }
    
    public boolean isActive(Long id) {
         try {
             AccountDto account = getAccount(id);
             return "ACTIVE".equalsIgnoreCase(account.getStatus());
         } catch (Exception e) {
             return false;
         }
    }
}

