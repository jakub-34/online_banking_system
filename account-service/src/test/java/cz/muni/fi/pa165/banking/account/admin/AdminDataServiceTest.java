package cz.muni.fi.pa165.banking.account.admin;

import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.data.repository.BankAccountRepository;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import cz.muni.fi.pa165.banking.account.util.TestSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AdminDataServiceTest {

    @Autowired
    private AdminDataService adminDataService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BankAccountRepository bankAccountRepository;

    // JMS auto-config is disabled in test (see src/test/resources/application.yml),
    // but AuditClient still needs a JmsTemplate to construct. Provide a mock.
    @MockitoBean
    private JmsTemplate jmsTemplate;

    @Test
    void clear_removesAllRows() {
        adminDataService.clear();

        assertThat(customerRepository.count()).isZero();
        assertThat(bankAccountRepository.count()).isZero();
    }

    @Test
    void reseed_producesDeterministicDataset() {
        adminDataService.reseed();

        List<Customer> customers = customerRepository.findAll();
        List<BankAccount> accounts = bankAccountRepository.findAll();

        assertThat(customers).hasSize(3);
        assertThat(customers).extracting(Customer::getEmail)
                .containsExactlyInAnyOrder(
                        "adam.novak@example.cz",
                        "eva.svobodova@example.cz",
                        "martin.horak@example.cz");

        assertThat(accounts).hasSize(3);
        assertThat(accounts).extracting(BankAccount::getAccountNumber)
                .allSatisfy(n -> assertThat(n).startsWith("CZ-"));
    }
}
