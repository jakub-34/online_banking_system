package cz.muni.fi.pa165.banking.account.data.repository;

import cz.muni.fi.pa165.banking.account.data.enums.AccountStatus;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    List<BankAccount> findByCustomerId(Long customerId);

    List<BankAccount> findByStatus(AccountStatus status);

    Optional<BankAccount> findByAccountNumber(String accountNumber);
}
