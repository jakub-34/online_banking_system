package cz.muni.fi.pa165.banking.currency.metrics;

import cz.muni.fi.pa165.banking.currency.data.repository.CurrencyRepository;
import cz.muni.fi.pa165.banking.currency.data.repository.ExchangeRateRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

/**
 * Domain metrics for currency-service exposed via /actuator/prometheus.
 * Counters track lifecycle events; gauges report live row counts from the DB.
 */
@Service
public class CurrencyMetricsService {

    private final Counter currenciesCreatedCounter;
    private final Counter currenciesDeletedCounter;
    private final Counter ratesCreatedCounter;
    private final Counter ratesDeletedCounter;
    private final Counter conversionsPerformedCounter;

    public CurrencyMetricsService(
            MeterRegistry meterRegistry,
            CurrencyRepository currencyRepository,
            ExchangeRateRepository exchangeRateRepository
    ) {
        this.currenciesCreatedCounter = Counter.builder("currency_currencies_created")
                .description("Total number of currencies created")
                .register(meterRegistry);
        this.currenciesDeletedCounter = Counter.builder("currency_currencies_deleted")
                .description("Total number of currencies deleted")
                .register(meterRegistry);
        this.ratesCreatedCounter = Counter.builder("currency_rates_created")
                .description("Total number of exchange rates created")
                .register(meterRegistry);
        this.ratesDeletedCounter = Counter.builder("currency_rates_deleted")
                .description("Total number of exchange rates deleted")
                .register(meterRegistry);
        this.conversionsPerformedCounter = Counter.builder("currency_conversions_performed")
                .description("Total number of currency conversions performed")
                .register(meterRegistry);

        meterRegistry.gauge("currency_currencies_current", currencyRepository, CurrencyRepository::count);
        meterRegistry.gauge("currency_rates_current", exchangeRateRepository, ExchangeRateRepository::count);
    }

    public void currencyCreated() {
        currenciesCreatedCounter.increment();
    }

    public void currencyDeleted() {
        currenciesDeletedCounter.increment();
    }

    public void rateCreated() {
        ratesCreatedCounter.increment();
    }

    public void rateDeleted() {
        ratesDeletedCounter.increment();
    }

    public void conversionPerformed() {
        conversionsPerformedCounter.increment();
    }
}
