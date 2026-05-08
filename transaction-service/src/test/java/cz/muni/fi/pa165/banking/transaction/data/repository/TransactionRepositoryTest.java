package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    void findBySourceAccountIdOrderByTimestampDesc_returnsOnlySourceTransactionsInDescOrder() {
        LocalDateTime base = LocalDateTime.now();
        Transaction newest = transaction(TransactionType.TRANSFER, 10L, 20L, TransactionStatus.COMPLETED, base.minusMinutes(5));
        Transaction oldest = transaction(TransactionType.WITHDRAWAL, 10L, null, TransactionStatus.COMPLETED, base.minusMinutes(30));
        Transaction otherSource = transaction(TransactionType.DEPOSIT, 11L, 20L, TransactionStatus.COMPLETED, base.minusMinutes(1));

        transactionRepository.saveAll(List.of(oldest, newest, otherSource));

        List<Transaction> result = transactionRepository.findBySourceAccountIdOrderByTimestampDesc(10L);

        assertEquals(2, result.size());
        assertEquals(10L, result.get(0).getSourceAccountId());
        assertEquals(10L, result.get(1).getSourceAccountId());
        assertTrue(result.get(0).getTimestamp().isAfter(result.get(1).getTimestamp()));
    }

    @Test
    void findByDestinationAccountIdOrderByTimestampDesc_returnsOnlyDestinationTransactionsInDescOrder() {
        LocalDateTime base = LocalDateTime.now();
        Transaction newest = transaction(TransactionType.DEPOSIT, null, 42L, TransactionStatus.COMPLETED, base.minusMinutes(3));
        Transaction oldest = transaction(TransactionType.TRANSFER, 12L, 42L, TransactionStatus.COMPLETED, base.minusMinutes(40));
        Transaction otherDestination = transaction(TransactionType.TRANSFER, 12L, 43L, TransactionStatus.COMPLETED, base.minusMinutes(1));

        transactionRepository.saveAll(List.of(oldest, newest, otherDestination));

        List<Transaction> result = transactionRepository.findByDestinationAccountIdOrderByTimestampDesc(42L);

        assertEquals(2, result.size());
        assertEquals(42L, result.get(0).getDestinationAccountId());
        assertEquals(42L, result.get(1).getDestinationAccountId());
        assertTrue(result.get(0).getTimestamp().isAfter(result.get(1).getTimestamp()));
    }

    @Test
    void findByStatusAndTimestampBetween_returnsOnlyMatchingTransactions() {
        Transaction completedInRange = transaction(TransactionType.DEPOSIT, 10L, 20L, TransactionStatus.COMPLETED, LocalDateTime.now().minusHours(2));
        Transaction failedInRange = transaction(TransactionType.TRANSFER, 10L, 21L, TransactionStatus.FAILED, LocalDateTime.now().minusHours(1));
        Transaction completedOutOfRange = transaction(TransactionType.WITHDRAWAL, 11L, null, TransactionStatus.COMPLETED, LocalDateTime.now().minusDays(5));

        transactionRepository.saveAll(List.of(completedInRange, failedInRange, completedOutOfRange));

        LocalDateTime from = LocalDateTime.now().minusHours(3);
        LocalDateTime to = LocalDateTime.now();

        List<Transaction> result = transactionRepository.findByStatusAndTimestampBetween(TransactionStatus.COMPLETED, from, to);

        assertEquals(1, result.size());
        assertEquals(TransactionStatus.COMPLETED, result.get(0).getStatus());
        assertEquals(10L, result.get(0).getSourceAccountId());
    }

    @Test
    void findByTypeAndSourceAccountId_returnsOnlyRequestedTypeForAccount() {
        Transaction transferForAccount = transaction(TransactionType.TRANSFER, 5L, 6L, TransactionStatus.COMPLETED, LocalDateTime.now().minusMinutes(20));
        Transaction depositForAccount = transaction(TransactionType.DEPOSIT, 5L, 6L, TransactionStatus.COMPLETED, LocalDateTime.now().minusMinutes(10));
        Transaction transferOtherAccount = transaction(TransactionType.TRANSFER, 7L, 8L, TransactionStatus.COMPLETED, LocalDateTime.now().minusMinutes(5));

        transactionRepository.saveAll(List.of(transferForAccount, depositForAccount, transferOtherAccount));

        List<Transaction> result = transactionRepository.findByTypeAndSourceAccountId(TransactionType.TRANSFER, 5L);

        assertEquals(1, result.size());
        assertEquals(TransactionType.TRANSFER, result.get(0).getType());
        assertEquals(5L, result.get(0).getSourceAccountId());
    }

    @Test
    void save_assignsGeneratedId() {
        Transaction t = transaction(TransactionType.DEPOSIT, null, 1L, TransactionStatus.COMPLETED, LocalDateTime.now());

        Transaction saved = transactionRepository.save(t);

        assertEquals(TransactionType.DEPOSIT, saved.getType());
        org.assertj.core.api.Assertions.assertThat(saved.getId()).isNotNull();
    }

    @Test
    void findById_existing_returnsPresent() {
        Transaction t = transactionRepository.save(transaction(
                TransactionType.WITHDRAWAL, 3L, null, TransactionStatus.COMPLETED, LocalDateTime.now()));

        org.assertj.core.api.Assertions.assertThat(transactionRepository.findById(t.getId())).isPresent();
    }

    @Test
    void deleteAllInBatch_emptiesTable() {
        transactionRepository.save(transaction(TransactionType.DEPOSIT, null, 1L, TransactionStatus.COMPLETED, LocalDateTime.now()));
        transactionRepository.save(transaction(TransactionType.WITHDRAWAL, 1L, null, TransactionStatus.COMPLETED, LocalDateTime.now()));

        transactionRepository.deleteAllInBatch();

        org.assertj.core.api.Assertions.assertThat(transactionRepository.count()).isZero();
    }

    private Transaction transaction(TransactionType type,
                                    Long sourceAccountId,
                                    Long destinationAccountId,
                                    TransactionStatus status,
                                    LocalDateTime timestamp) {
        Transaction transaction = new Transaction();
        transaction.setType(type);
        transaction.setAmount(new BigDecimal("100.00"));
        transaction.setCurrency("CZK");
        transaction.setSourceAccountId(sourceAccountId);
        transaction.setDestinationAccountId(destinationAccountId);
        transaction.setStatus(status);
        transaction.setTimestamp(timestamp);
        transaction.setExchangeRate(BigDecimal.ONE);
        transaction.setConvertedAmount(new BigDecimal("100.00"));
        return transaction;
    }
}


