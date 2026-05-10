package cz.muni.fi.pa165.banking.account.admin;

import cz.muni.fi.pa165.banking.account.data.enums.AccountStatus;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.data.repository.BankAccountRepository;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin operations exposed for development and the showcase scenario:
 * - clear()  truncates customer and bank_account tables.
 * - reseed() clears and re-inserts a small deterministic dataset.
 * <p>
 * The Liquibase changesets seed the database on first startup; this service
 * provides on-demand reset/reseed at runtime. Both operations are guarded by
 * SCOPE_test_write in SecurityConfig.
 */
@Service
public class AdminDataService {

    private final CustomerRepository customerRepository;
    private final BankAccountRepository bankAccountRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminDataService(CustomerRepository customerRepository,
                            BankAccountRepository bankAccountRepository) {
        this.customerRepository = customerRepository;
        this.bankAccountRepository = bankAccountRepository;
    }

    @Transactional
    public void clear() {
        bankAccountRepository.deleteAllInBatch();
        customerRepository.deleteAllInBatch();
        entityManager.createNativeQuery("ALTER TABLE bank_accounts ALTER COLUMN id RESTART WITH 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE customers ALTER COLUMN id RESTART WITH 1").executeUpdate();
    }

    @Transactional
    public void reseed() {
        clear();

        Customer adam = new Customer("Adam", "Novak", "adam.novak@example.cz");
        adam.setDateOfBirth(LocalDate.of(1986, 3, 12));
        adam.setPhone("+420 605 112 233");
        adam.setAddress("Kounicova 12, 602 00 Brno");
        adam.setPreferredCurrency("CZK");

        Customer eva = new Customer("Eva", "Svobodova", "eva.svobodova@example.cz");
        eva.setDateOfBirth(LocalDate.of(1992, 7, 4));
        eva.setPhone("+420 731 998 010");
        eva.setAddress("Veveri 95, 602 00 Brno");
        eva.setPreferredCurrency("CZK");

        Customer martin = new Customer("Martin", "Horak", "martin.horak@example.cz");
        martin.setDateOfBirth(LocalDate.of(1979, 11, 23));
        martin.setPhone("+420 776 442 118");
        martin.setAddress("Lidicka 30, 602 00 Brno");
        martin.setPreferredCurrency("EUR");

        List<Customer> savedCustomers = customerRepository.saveAll(List.of(adam, eva, martin));

        BankAccount adamCzk = account("CZ-1001-2645-7711", "CZK", new BigDecimal("42500.50"),
                AccountStatus.ACTIVE, savedCustomers.get(0),
                LocalDateTime.of(2024, 9, 12, 10, 15));
        BankAccount evaCzk = account("CZ-1002-7711-3344", "CZK", new BigDecimal("8765.20"),
                AccountStatus.ACTIVE, savedCustomers.get(1),
                LocalDateTime.of(2024, 11, 20, 14, 1));
        BankAccount martinEur = account("CZ-1003-5566-2211", "EUR", new BigDecimal("14990.00"),
                AccountStatus.ACTIVE, savedCustomers.get(2),
                LocalDateTime.of(2025, 2, 15, 9, 30));
        bankAccountRepository.saveAll(List.of(adamCzk, evaCzk, martinEur));
    }

    public Long findFirstCustomerId() {
        return customerRepository.findAll().stream()
                .map(Customer::getId)
                .findFirst()
                .orElseThrow();
    }

    private static BankAccount account(String number, String currency, BigDecimal balance,
                                       AccountStatus status, Customer customer, LocalDateTime createdAt) {
        BankAccount a = new BankAccount();
        a.setAccountNumber(number);
        a.setCurrencyCode(currency);
        a.setBalance(balance);
        a.setStatus(status);
        a.setCreatedAt(createdAt);
        a.setCustomer(customer);
        return a;
    }
}
