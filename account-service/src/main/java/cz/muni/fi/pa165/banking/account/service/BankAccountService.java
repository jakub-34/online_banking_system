package cz.muni.fi.pa165.banking.account.service;

import cz.muni.fi.pa165.banking.account.data.enums.AccountStatus;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.repository.BankAccountRepository;
import cz.muni.fi.pa165.banking.account.exceptions.InsufficientFundsException;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.metrics.AccountMetricsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final AccountMetricsService metrics;

    @Autowired
    public BankAccountService(BankAccountRepository bankAccountRepository, AccountMetricsService metrics) {
        this.bankAccountRepository = bankAccountRepository;
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public BankAccount findById(Long id) {
        return bankAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<BankAccount> findByCustomerId(Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId);
    }

    @Transactional
    public BankAccount createAccount(BankAccount bankAccount) {
        bankAccount.setAccountNumber(generateAccountNumber());
        bankAccount.setStatus(AccountStatus.ACTIVE);
        bankAccount.setBalance(BigDecimal.ZERO);
        BankAccount saved = bankAccountRepository.save(bankAccount);
        metrics.accountOpened();
        return saved;
    }

    @Transactional
    public BankAccount freezeAccount(Long id) {
        BankAccount account = findById(id);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            metrics.operationFailed();
            throw new IllegalArgumentException(
                    "Only ACTIVE accounts can be frozen. Current status: " + account.getStatus());
        }
        account.setStatus(AccountStatus.FROZEN);
        BankAccount saved = bankAccountRepository.save(account);
        metrics.accountFrozen();
        return saved;
    }

    @Transactional
    public BankAccount unfreezeAccount(Long id) {
        BankAccount account = findById(id);
        if (account.getStatus() != AccountStatus.FROZEN) {
            metrics.operationFailed();
            throw new IllegalArgumentException(
                    "Only FROZEN accounts can be unfrozen. Current status: " + account.getStatus());
        }
        account.setStatus(AccountStatus.ACTIVE);
        return bankAccountRepository.save(account);
    }

    @Transactional
    public BankAccount closeAccount(Long id) {
        BankAccount account = findById(id);
        if (account.getStatus() == AccountStatus.CLOSED) {
            metrics.operationFailed();
            throw new IllegalArgumentException("Account is already closed");
        }
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            metrics.operationFailed();
            throw new IllegalArgumentException(
                    "Account balance must be zero before closing. Current balance: " + account.getBalance());
        }
        account.setStatus(AccountStatus.CLOSED);
        BankAccount saved = bankAccountRepository.save(account);
        metrics.accountClosed();
        return saved;
    }

    @Transactional
    public BankAccount creditAccount(Long id, BigDecimal amount) {
        BankAccount account = findById(id);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            metrics.operationFailed();
            throw new IllegalArgumentException(
                    "Only ACTIVE accounts can be credited. Current status: " + account.getStatus());
        }
        account.setBalance(account.getBalance().add(amount));
        BankAccount saved = bankAccountRepository.save(account);
        metrics.creditPerformed();
        return saved;
    }

    @Transactional
    public BankAccount debitAccount(Long id, BigDecimal amount) {
        BankAccount account = findById(id);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            metrics.operationFailed();
            throw new IllegalArgumentException(
                    "Only ACTIVE accounts can be debited. Current status: " + account.getStatus());
        }
        if (account.getBalance().compareTo(amount) < 0) {
            metrics.operationFailed();
            throw new InsufficientFundsException(
                    "Insufficient funds. Available: " + account.getBalance() + ", requested: " + amount);
        }
        account.setBalance(account.getBalance().subtract(amount));
        BankAccount saved = bankAccountRepository.save(account);
        metrics.debitPerformed();
        return saved;
    }

    private String generateAccountNumber() {
        return "ACC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
