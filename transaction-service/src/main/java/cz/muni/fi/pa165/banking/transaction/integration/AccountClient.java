package cz.muni.fi.pa165.banking.transaction.integration;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;

import java.math.BigDecimal;

public interface AccountClient {

    AccountDto getAccount(Long id);

    void credit(Long id, BigDecimal amount);

    void debit(Long id, BigDecimal amount);

    default boolean isActive(Long id) {
        try {
            AccountDto account = getAccount(id);
            return "ACTIVE".equalsIgnoreCase(account.getStatus());
        } catch (Exception e) {
            return false;
        }
    }

}
