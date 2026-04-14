package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PutExchange;

import java.math.BigDecimal;

public interface AccountClient {

    @GetExchange("/accounts/{id}")
    AccountDto getAccount(@PathVariable("id") Long id);

    @PutExchange("/accounts/{id}/credit")
    void creditRaw(@PathVariable("id") Long id, @RequestBody BalanceUpdateRequest request);

    @PutExchange("/accounts/{id}/debit")
    void debitRaw(@PathVariable("id") Long id, @RequestBody BalanceUpdateRequest request);

    default void credit(Long id, BigDecimal amount) {
        creditRaw(id, new BalanceUpdateRequest(amount));
    }

    default void debit(Long id, BigDecimal amount) {
        debitRaw(id, new BalanceUpdateRequest(amount));
    }

    default boolean isActive(Long id) {
        try {
            AccountDto account = getAccount(id);
            return "ACTIVE".equalsIgnoreCase(account.getStatus());
        } catch (Exception e) {
            return false;
        }
    }

    record BalanceUpdateRequest(BigDecimal amount) {}
}
