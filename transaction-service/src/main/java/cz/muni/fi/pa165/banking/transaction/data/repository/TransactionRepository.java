package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findBySourceAccountIdOrderByTimestampDesc(Long accountId);
    List<Transaction> findByDestinationAccountIdOrderByTimestampDesc(Long accountId);

    List<Transaction> findByStatusAndTimestampBetween(TransactionStatus status, LocalDateTime from, LocalDateTime to);
    List<Transaction> findByTypeAndSourceAccountId(TransactionType type, Long sourceAccountId);
}

