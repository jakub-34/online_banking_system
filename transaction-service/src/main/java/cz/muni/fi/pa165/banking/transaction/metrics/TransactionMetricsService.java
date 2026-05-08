package cz.muni.fi.pa165.banking.transaction.metrics;

import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

/**
 * Domain metrics for transaction-service exposed via /actuator/prometheus.
 * <p>
 * Counters track lifecycle events; gauges report live row counts driven
 * directly by the JPA repositories so the values stay in sync with the DB.
 */
@Service
public class TransactionMetricsService {

    private final Counter depositsCounter;
    private final Counter withdrawalsCounter;
    private final Counter transfersCounter;
    private final Counter transferFailuresCounter;
    private final Counter scheduledPaymentsCreatedCounter;
    private final Counter scheduledPaymentsExecutedCounter;
    private final Counter scheduledPaymentsFailedCounter;

    public TransactionMetricsService(
            MeterRegistry meterRegistry,
            TransactionRepository transactionRepository,
            ScheduledPaymentRepository scheduledPaymentRepository
    ) {
        this.depositsCounter = Counter.builder("transaction_deposits")
                .description("Total number of deposits processed")
                .register(meterRegistry);
        this.withdrawalsCounter = Counter.builder("transaction_withdrawals")
                .description("Total number of withdrawals processed")
                .register(meterRegistry);
        this.transfersCounter = Counter.builder("transaction_transfers")
                .description("Total number of transfers processed")
                .register(meterRegistry);
        this.transferFailuresCounter = Counter.builder("transaction_failures")
                .description("Total number of transactions that failed business validation")
                .register(meterRegistry);
        this.scheduledPaymentsCreatedCounter = Counter.builder("transaction_scheduled_payments_created")
                .description("Total number of scheduled payments created")
                .register(meterRegistry);
        this.scheduledPaymentsExecutedCounter = Counter.builder("transaction_scheduled_payments_executed")
                .description("Total number of scheduled payment executions that succeeded")
                .register(meterRegistry);
        this.scheduledPaymentsFailedCounter = Counter.builder("transaction_scheduled_payments_failed")
                .description("Total number of scheduled payment executions that failed")
                .register(meterRegistry);

        meterRegistry.gauge("transaction_transactions_current", transactionRepository, TransactionRepository::count);
        meterRegistry.gauge("transaction_scheduled_payments_current", scheduledPaymentRepository, ScheduledPaymentRepository::count);
    }

    public void depositPerformed() {
        depositsCounter.increment();
    }

    public void withdrawalPerformed() {
        withdrawalsCounter.increment();
    }

    public void transferPerformed() {
        transfersCounter.increment();
    }

    public void transactionFailed() {
        transferFailuresCounter.increment();
    }

    public void scheduledPaymentCreated() {
        scheduledPaymentsCreatedCounter.increment();
    }

    public void scheduledPaymentExecuted() {
        scheduledPaymentsExecutedCounter.increment();
    }

    public void scheduledPaymentFailed() {
        scheduledPaymentsFailedCounter.increment();
    }
}
