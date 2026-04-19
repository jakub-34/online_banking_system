package cz.muni.fi.pa165.banking.account.data.repository;

import cz.muni.fi.pa165.banking.account.data.enums.AccountStatus;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BankAccountRepositoryTest {

    @Autowired
    private BankAccountRepository bankAccountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private Customer savedCustomer;

    @BeforeEach
    void setUp() {
        savedCustomer = customerRepository.save(new Customer("John", "Doe", "john@example.com"));
    }

    private BankAccount createAccount(String accountNumber, String currencyCode, AccountStatus status) {
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        account.setCurrencyCode(currencyCode);
        account.setStatus(status);
        account.setBalance(BigDecimal.ZERO);
        account.setCustomer(savedCustomer);
        return bankAccountRepository.save(account);
    }

    @Test
    void save_validAccount_persistsAndGeneratesId() {
        BankAccount account = createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);

        assertThat(account.getId()).isNotNull();
        assertThat(account.getAccountNumber()).isEqualTo("ACC-00000001");
    }

    @Test
    void findById_existingAccount_returnsAccount() {
        BankAccount saved = createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);

        Optional<BankAccount> found = bankAccountRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getCurrencyCode()).isEqualTo("CZK");
    }

    @Test
    void findById_nonExistingAccount_returnsEmpty() {
        Optional<BankAccount> found = bankAccountRepository.findById(999L);

        assertThat(found).isEmpty();
    }

    @Test
    void findByCustomerId_accountsExist_returnsList() {
        createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);
        createAccount("ACC-00000002", "EUR", AccountStatus.ACTIVE);

        Customer otherCustomer = customerRepository.save(new Customer("Jane", "Doe", "jane@example.com"));
        BankAccount otherAccount = new BankAccount();
        otherAccount.setAccountNumber("ACC-00000003");
        otherAccount.setCurrencyCode("USD");
        otherAccount.setCustomer(otherCustomer);
        bankAccountRepository.save(otherAccount);

        List<BankAccount> result = bankAccountRepository.findByCustomerId(savedCustomer.getId());

        assertThat(result).hasSize(2);
    }

    @Test
    void findByCustomerId_noAccounts_returnsEmptyList() {
        Customer otherCustomer = customerRepository.save(new Customer("Jane", "Doe", "jane@example.com"));

        List<BankAccount> result = bankAccountRepository.findByCustomerId(otherCustomer.getId());

        assertThat(result).isEmpty();
    }

    @Test
    void findByStatus_matchingAccounts_returnsList() {
        createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);
        createAccount("ACC-00000002", "EUR", AccountStatus.FROZEN);
        createAccount("ACC-00000003", "USD", AccountStatus.ACTIVE);

        List<BankAccount> activeAccounts = bankAccountRepository.findByStatus(AccountStatus.ACTIVE);

        assertThat(activeAccounts).hasSize(2);
        assertThat(activeAccounts).allMatch(a -> a.getStatus() == AccountStatus.ACTIVE);
    }

    @Test
    void findByStatus_noMatches_returnsEmptyList() {
        createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);

        List<BankAccount> closedAccounts = bankAccountRepository.findByStatus(AccountStatus.CLOSED);

        assertThat(closedAccounts).isEmpty();
    }

    @Test
    void findByAccountNumber_existingNumber_returnsAccount() {
        createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);

        Optional<BankAccount> found = bankAccountRepository.findByAccountNumber("ACC-00000001");

        assertThat(found).isPresent();
        assertThat(found.get().getCurrencyCode()).isEqualTo("CZK");
    }

    @Test
    void findByAccountNumber_nonExistingNumber_returnsEmpty() {
        Optional<BankAccount> found = bankAccountRepository.findByAccountNumber("ACC-NONEXIST");

        assertThat(found).isEmpty();
    }

    @Test
    void deleteById_existingAccount_removesAccount() {
        BankAccount saved = createAccount("ACC-00000001", "CZK", AccountStatus.ACTIVE);

        bankAccountRepository.deleteById(saved.getId());

        assertThat(bankAccountRepository.findById(saved.getId())).isEmpty();
    }
}
