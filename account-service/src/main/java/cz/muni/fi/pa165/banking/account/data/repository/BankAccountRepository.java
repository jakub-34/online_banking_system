package cz.muni.fi.pa165.banking.account.data.repository;

import cz.muni.fi.pa165.banking.account.data.model.BankAccount;

import java.util.List;
import java.util.Optional;

public interface BankAccountRepository {

    Optional<BankAccount> findById(Long id);

    List<BankAccount> findAll();

    BankAccount save(BankAccount bankAccount);

    void deleteById(Long id);

    List<BankAccount> findByCustomerId(Long customerId);
}
