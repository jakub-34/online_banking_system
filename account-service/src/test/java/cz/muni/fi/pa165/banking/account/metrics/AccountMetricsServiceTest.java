package cz.muni.fi.pa165.banking.account.metrics;

import cz.muni.fi.pa165.banking.account.data.repository.BankAccountRepository;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountMetricsServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private BankAccountRepository bankAccountRepository;

    private MeterRegistry registry;
    private AccountMetricsService metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        when(customerRepository.count()).thenReturn(3L);
        when(bankAccountRepository.count()).thenReturn(7L);
        metrics = new AccountMetricsService(registry, customerRepository, bankAccountRepository);
    }

    @Test
    void counters_areRegisteredWithExpectedNamesAndDescriptions() {
        assertThat(registry.find("account_customers_created").counter()).isNotNull();
        assertThat(registry.find("account_accounts_opened").counter()).isNotNull();
        assertThat(registry.find("account_credit_operations").counter()).isNotNull();
        assertThat(registry.find("account_debit_operations").counter()).isNotNull();
        assertThat(registry.find("account_operation_failures").counter()).isNotNull();
    }

    @Test
    void gauges_reflectRepositoryCounts() {
        assertThat(registry.find("account_customers_current").gauge().value()).isEqualTo(3.0);
        assertThat(registry.find("account_accounts_current").gauge().value()).isEqualTo(7.0);
    }

    @Test
    void incrementMethods_incrementCounters() {
        metrics.customerCreated();
        metrics.customerCreated();
        metrics.accountOpened();
        metrics.creditPerformed();
        metrics.debitPerformed();
        metrics.operationFailed();

        assertThat(registry.find("account_customers_created").counter().count()).isEqualTo(2.0);
        assertThat(registry.find("account_accounts_opened").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("account_credit_operations").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("account_debit_operations").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("account_operation_failures").counter().count()).isEqualTo(1.0);
    }
}
