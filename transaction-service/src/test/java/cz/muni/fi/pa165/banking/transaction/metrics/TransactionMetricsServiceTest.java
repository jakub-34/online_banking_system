package cz.muni.fi.pa165.banking.transaction.metrics;

import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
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
class TransactionMetricsServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private ScheduledPaymentRepository scheduledPaymentRepository;

    private MeterRegistry registry;
    private TransactionMetricsService metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        when(transactionRepository.count()).thenReturn(8L);
        when(scheduledPaymentRepository.count()).thenReturn(4L);
        metrics = new TransactionMetricsService(registry, transactionRepository, scheduledPaymentRepository);
    }

    @Test
    void counters_areRegisteredWithExpectedNames() {
        assertThat(registry.find("transaction_deposits").counter()).isNotNull();
        assertThat(registry.find("transaction_withdrawals").counter()).isNotNull();
        assertThat(registry.find("transaction_transfers").counter()).isNotNull();
        assertThat(registry.find("transaction_failures").counter()).isNotNull();
        assertThat(registry.find("transaction_scheduled_payments_created").counter()).isNotNull();
        assertThat(registry.find("transaction_scheduled_payments_executed").counter()).isNotNull();
        assertThat(registry.find("transaction_scheduled_payments_failed").counter()).isNotNull();
    }

    @Test
    void gauges_reflectRepositoryCounts() {
        assertThat(registry.find("transaction_transactions_current").gauge().value()).isEqualTo(8.0);
        assertThat(registry.find("transaction_scheduled_payments_current").gauge().value()).isEqualTo(4.0);
    }

    @Test
    void incrementMethods_incrementCounters() {
        metrics.depositPerformed();
        metrics.depositPerformed();
        metrics.withdrawalPerformed();
        metrics.transferPerformed();
        metrics.transactionFailed();

        assertThat(registry.find("transaction_deposits").counter().count()).isEqualTo(2.0);
        assertThat(registry.find("transaction_withdrawals").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("transaction_transfers").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("transaction_failures").counter().count()).isEqualTo(1.0);
    }

    @Test
    void scheduledPaymentMetrics_incrementIndependently() {
        metrics.scheduledPaymentCreated();
        metrics.scheduledPaymentExecuted();
        metrics.scheduledPaymentExecuted();
        metrics.scheduledPaymentFailed();

        assertThat(registry.find("transaction_scheduled_payments_created").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("transaction_scheduled_payments_executed").counter().count()).isEqualTo(2.0);
        assertThat(registry.find("transaction_scheduled_payments_failed").counter().count()).isEqualTo(1.0);
    }

    @Test
    void countersStartAtZero_beforeAnyInvocation() {
        assertThat(registry.find("transaction_deposits").counter().count()).isZero();
        assertThat(registry.find("transaction_withdrawals").counter().count()).isZero();
        assertThat(registry.find("transaction_transfers").counter().count()).isZero();
        assertThat(registry.find("transaction_failures").counter().count()).isZero();
    }
}
