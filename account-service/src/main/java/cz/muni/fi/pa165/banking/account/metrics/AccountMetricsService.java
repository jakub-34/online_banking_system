package cz.muni.fi.pa165.banking.account.metrics;

import cz.muni.fi.pa165.banking.account.data.repository.BankAccountRepository;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

/**
 * Domain metrics for account-service exposed via /actuator/prometheus.
 * <p>
 * Counters track lifecycle events; gauges report live row counts driven
 * directly by the JPA repositories so the values stay in sync with the DB.
 */
@Service
public class AccountMetricsService {

    private final Counter customersCreatedCounter;
    private final Counter customersDeletedCounter;
    private final Counter accountsOpenedCounter;
    private final Counter accountsFrozenCounter;
    private final Counter accountsClosedCounter;
    private final Counter creditOperationsCounter;
    private final Counter debitOperationsCounter;
    private final Counter operationFailuresCounter;

    public AccountMetricsService(
            MeterRegistry meterRegistry,
            CustomerRepository customerRepository,
            BankAccountRepository bankAccountRepository
    ) {
        this.customersCreatedCounter = Counter.builder("account_customers_created")
                .description("Total number of customers created")
                .register(meterRegistry);
        this.customersDeletedCounter = Counter.builder("account_customers_deleted")
                .description("Total number of customers deleted")
                .register(meterRegistry);
        this.accountsOpenedCounter = Counter.builder("account_accounts_opened")
                .description("Total number of bank accounts opened")
                .register(meterRegistry);
        this.accountsFrozenCounter = Counter.builder("account_accounts_frozen")
                .description("Total number of bank accounts frozen")
                .register(meterRegistry);
        this.accountsClosedCounter = Counter.builder("account_accounts_closed")
                .description("Total number of bank accounts closed")
                .register(meterRegistry);
        this.creditOperationsCounter = Counter.builder("account_credit_operations")
                .description("Total number of successful credit operations")
                .register(meterRegistry);
        this.debitOperationsCounter = Counter.builder("account_debit_operations")
                .description("Total number of successful debit operations")
                .register(meterRegistry);
        this.operationFailuresCounter = Counter.builder("account_operation_failures")
                .description("Total number of account operations that failed business validation")
                .register(meterRegistry);

        meterRegistry.gauge("account_customers_current", customerRepository, CustomerRepository::count);
        meterRegistry.gauge("account_accounts_current", bankAccountRepository, BankAccountRepository::count);
    }

    public void customerCreated() {
        customersCreatedCounter.increment();
    }

    public void customerDeleted() {
        customersDeletedCounter.increment();
    }

    public void accountOpened() {
        accountsOpenedCounter.increment();
    }

    public void accountFrozen() {
        accountsFrozenCounter.increment();
    }

    public void accountClosed() {
        accountsClosedCounter.increment();
    }

    public void creditPerformed() {
        creditOperationsCounter.increment();
    }

    public void debitPerformed() {
        debitOperationsCounter.increment();
    }

    public void operationFailed() {
        operationFailuresCounter.increment();
    }
}
