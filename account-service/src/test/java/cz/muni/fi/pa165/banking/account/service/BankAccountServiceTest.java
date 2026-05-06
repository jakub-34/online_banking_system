package cz.muni.fi.pa165.banking.account.service;

import cz.muni.fi.pa165.banking.account.data.enums.AccountStatus;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.data.repository.BankAccountRepository;
import cz.muni.fi.pa165.banking.account.exceptions.InsufficientFundsException;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.metrics.AccountMetricsService;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class BankAccountServiceTest {

    @Mock
    private BankAccountRepository bankAccountRepository;

    @Mock
    private AccountMetricsService metrics;

    @InjectMocks
    private BankAccountService bankAccountService;

    @Test
    void findById_accountFound_returnsAccount() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        BankAccount result = bankAccountService.findById(TestDataFactory.ACCOUNT_ID);

        assertThat(result).isEqualTo(account);
    }

    @Test
    void findById_accountNotFound_throwsResourceNotFoundException() {
        Mockito.when(bankAccountRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> bankAccountService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Bank account not found with id: 99");
    }

    @Test
    void findByCustomerId_accountsExist_returnsAccounts() {
        List<BankAccount> accounts = List.of(TestDataFactory.bankAccountEntity());
        Mockito.when(bankAccountRepository.findByCustomerId(TestDataFactory.CUSTOMER_ID))
                .thenReturn(accounts);

        List<BankAccount> result = bankAccountService.findByCustomerId(TestDataFactory.CUSTOMER_ID);

        assertThat(result).hasSize(1);
    }

    @Test
    void createAccount_validAccount_setsDefaultsAndSaves() {
        Customer customer = new Customer();
        customer.setId(TestDataFactory.CUSTOMER_ID);

        BankAccount account = new BankAccount();
        account.setCurrencyCode("CZK");
        account.setCustomer(customer);

        Mockito.when(bankAccountRepository.save(Mockito.any(BankAccount.class)))
                .thenAnswer(invocation -> {
                    BankAccount saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        BankAccount result = bankAccountService.createAccount(account);

        assertThat(result.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(result.getBalance()).isEqualTo(BigDecimal.ZERO);
        assertThat(result.getAccountNumber()).isNotNull();
        assertThat(result.getAccountNumber()).startsWith("ACC-");
    }

    @Test
    void freezeAccount_activeAccount_setsFrozenStatus() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));
        Mockito.when(bankAccountRepository.save(account)).thenReturn(account);

        BankAccount result = bankAccountService.freezeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(AccountStatus.FROZEN);
    }

    @Test
    void freezeAccount_frozenAccount_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.frozenBankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.freezeAccount(TestDataFactory.ACCOUNT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only ACTIVE accounts can be frozen");
    }

    @Test
    void freezeAccount_closedAccount_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        account.setStatus(AccountStatus.CLOSED);
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.freezeAccount(TestDataFactory.ACCOUNT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only ACTIVE accounts can be frozen");
    }

    @Test
    void unfreezeAccount_frozenAccount_setsActiveStatus() {
        BankAccount account = TestDataFactory.frozenBankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));
        Mockito.when(bankAccountRepository.save(account)).thenReturn(account);

        BankAccount result = bankAccountService.unfreezeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void unfreezeAccount_activeAccount_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.unfreezeAccount(TestDataFactory.ACCOUNT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only FROZEN accounts can be unfrozen");
    }

    @Test
    void closeAccount_activeAccountWithZeroBalance_setsClosedStatus() {
        BankAccount account = TestDataFactory.bankAccountEntityWithZeroBalance();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));
        Mockito.when(bankAccountRepository.save(account)).thenReturn(account);

        BankAccount result = bankAccountService.closeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(AccountStatus.CLOSED);
    }

    @Test
    void closeAccount_accountWithNonZeroBalance_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.closeAccount(TestDataFactory.ACCOUNT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Account balance must be zero before closing");
    }

    @Test
    void closeAccount_alreadyClosed_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        account.setStatus(AccountStatus.CLOSED);
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.closeAccount(TestDataFactory.ACCOUNT_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Account is already closed");
    }

    @Test
    void creditAccount_activeAccount_increasesBalance() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));
        Mockito.when(bankAccountRepository.save(account)).thenReturn(account);

        BankAccount result = bankAccountService.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500));

        assertThat(result.getBalance()).isEqualTo(BigDecimal.valueOf(1500));
    }

    @Test
    void creditAccount_frozenAccount_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.frozenBankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only ACTIVE accounts can be credited");
    }

    @Test
    void creditAccount_closedAccount_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        account.setStatus(AccountStatus.CLOSED);
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only ACTIVE accounts can be credited");
    }

    @Test
    void debitAccount_activeAccountSufficientFunds_decreasesBalance() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));
        Mockito.when(bankAccountRepository.save(account)).thenReturn(account);

        BankAccount result = bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200));

        assertThat(result.getBalance()).isEqualTo(BigDecimal.valueOf(800));
    }

    @Test
    void debitAccount_insufficientFunds_throwsInsufficientFundsException() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(5000)))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("Insufficient funds");
    }

    @Test
    void debitAccount_frozenAccount_throwsIllegalArgumentException() {
        BankAccount account = TestDataFactory.frozenBankAccountEntity();
        Mockito.when(bankAccountRepository.findById(TestDataFactory.ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only ACTIVE accounts can be debited");
    }
}
