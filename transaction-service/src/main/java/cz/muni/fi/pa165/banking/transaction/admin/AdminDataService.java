package cz.muni.fi.pa165.banking.transaction.admin;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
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
 * - clear()  truncates transactions and scheduled_payments tables.
 * - reseed() clears and re-inserts a small deterministic dataset.
 * <p>
 * The Liquibase changesets seed the database on first startup; this service
 * provides on-demand reset/reseed at runtime. Both operations are guarded by
 * SCOPE_test_write in SecurityConfig.
 */
@Service
public class AdminDataService {

    private final TransactionRepository transactionRepository;
    private final ScheduledPaymentRepository scheduledPaymentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public AdminDataService(TransactionRepository transactionRepository,
                            ScheduledPaymentRepository scheduledPaymentRepository) {
        this.transactionRepository = transactionRepository;
        this.scheduledPaymentRepository = scheduledPaymentRepository;
    }

    @Transactional
    public void clear() {
        transactionRepository.deleteAllInBatch();
        scheduledPaymentRepository.deleteAllInBatch();
        entityManager.createNativeQuery("ALTER TABLE transactions ALTER COLUMN id RESTART WITH 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE scheduled_payments ALTER COLUMN id RESTART WITH 1").executeUpdate();
    }

    @Transactional
    public void reseed() {
        clear();

        Transaction deposit = transaction(TransactionType.DEPOSIT, new BigDecimal("1500.00"), "CZK",
                null, 1L, LocalDateTime.of(2026, 4, 1, 9, 30));
        Transaction withdrawal = transaction(TransactionType.WITHDRAWAL, new BigDecimal("400.00"), "CZK",
                1L, null, LocalDateTime.of(2026, 4, 5, 11, 15));
        Transaction transfer = transaction(TransactionType.TRANSFER, new BigDecimal("250.00"), "CZK",
                1L, 3L, LocalDateTime.of(2026, 4, 10, 14, 0));
        transactionRepository.saveAll(List.of(deposit, withdrawal, transfer));

        ScheduledPayment monthly = scheduledPayment(1L, 3L, new BigDecimal("500.00"),
                Recurrence.MONTHLY, LocalDate.of(2026, 6, 1),
                LocalDateTime.of(2026, 4, 1, 8, 0));
        ScheduledPayment weekly = scheduledPayment(3L, 7L, new BigDecimal("120.00"),
                Recurrence.WEEKLY, LocalDate.of(2026, 5, 13),
                LocalDateTime.of(2026, 4, 1, 8, 0));
        scheduledPaymentRepository.saveAll(List.of(monthly, weekly));
    }

    private static Transaction transaction(TransactionType type, BigDecimal amount, String currency,
                                           Long sourceAccountId, Long destinationAccountId,
                                           LocalDateTime timestamp) {
        Transaction t = new Transaction();
        t.setType(type);
        t.setAmount(amount);
        t.setCurrency(currency);
        t.setSourceAccountId(sourceAccountId);
        t.setDestinationAccountId(destinationAccountId);
        t.setStatus(TransactionStatus.COMPLETED);
        t.setTimestamp(timestamp);
        t.setExchangeRate(BigDecimal.ONE);
        t.setConvertedAmount(amount);
        return t;
    }

    private static ScheduledPayment scheduledPayment(Long sourceAccountId, Long destinationAccountId,
                                                     BigDecimal amount, Recurrence recurrence,
                                                     LocalDate nextExecutionDate, LocalDateTime createdAt) {
        ScheduledPayment p = new ScheduledPayment();
        p.setSourceAccountId(sourceAccountId);
        p.setDestinationAccountId(destinationAccountId);
        p.setAmount(amount);
        p.setRecurrence(recurrence);
        p.setNextExecutionDate(nextExecutionDate);
        p.setStatus(ScheduledPaymentStatus.ACTIVE);
        p.setCreatedAt(createdAt);
        p.setFailureCount(0);
        return p;
    }
}
