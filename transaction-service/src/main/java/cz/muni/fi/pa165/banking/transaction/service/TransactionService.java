package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.metrics.TransactionMetricsService;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final AccountClient accountClient;
    private final CurrencyClient currencyClient;
    private final AuditLogMessageProducer auditLogMessageProducer;
    private final ObjectMapper objectMapper;
    private final TransactionMetricsService metrics;

    @Autowired
    public TransactionService(TransactionRepository transactionRepository,
                              AccountClient accountClient,
                              CurrencyClient currencyClient,
                              AuditLogMessageProducer auditLogMessageProducer,
                              ObjectMapper objectMapper,
                              TransactionMetricsService metrics) {
        this.transactionRepository = transactionRepository;
        this.accountClient = accountClient;
        this.currencyClient = currencyClient;
        this.auditLogMessageProducer = auditLogMessageProducer;
        this.objectMapper = objectMapper;
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public Transaction findById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactionsForAccount(Long accountId) {
        List<Transaction> outgoing = transactionRepository.findBySourceAccountIdOrderByTimestampDesc(accountId);
        List<Transaction> incoming = transactionRepository.findByDestinationAccountIdOrderByTimestampDesc(accountId);
        return Stream.concat(outgoing.stream(), incoming.stream())
                .sorted(Comparator.comparing(Transaction::getTimestamp).reversed())
                .collect(Collectors.toList());
    }

    @Transactional
    public Transaction createDeposit(Long accountId, BigDecimal amount) {
        try {
            AccountDto account = accountClient.getAccount(accountId);

            accountClient.credit(accountId, amount);

            Transaction t = new Transaction();
            t.setType(TransactionType.DEPOSIT);
            t.setDestinationAccountId(accountId);
            t.setAmount(amount);
            t.setCurrency(account.getCurrencyCode());
            t.setConvertedAmount(amount);
            t.setExchangeRate(BigDecimal.ONE);
            t.setStatus(TransactionStatus.COMPLETED);
            t.setTimestamp(LocalDateTime.now());
            Transaction saved = transactionRepository.save(t);
            logTransaction(saved);
            metrics.depositPerformed();
            return saved;
        } catch (RuntimeException e) {
            metrics.transactionFailed();
            throw e;
        }
    }

    @Transactional
    public Transaction createWithdraw(Long accountId, BigDecimal amount) {
        try {
            AccountDto account = accountClient.getAccount(accountId);

            accountClient.debit(accountId, amount);

            Transaction t = new Transaction();
            t.setType(TransactionType.WITHDRAWAL);
            t.setSourceAccountId(accountId);
            t.setAmount(amount);
            t.setCurrency(account.getCurrencyCode());
            t.setConvertedAmount(amount);
            t.setExchangeRate(BigDecimal.ONE);
            t.setStatus(TransactionStatus.COMPLETED);
            t.setTimestamp(LocalDateTime.now());
            Transaction saved = transactionRepository.save(t);
            logTransaction(saved);
            metrics.withdrawalPerformed();
            return saved;
        } catch (RuntimeException e) {
            metrics.transactionFailed();
            throw e;
        }
    }

    @Transactional
    public Transaction createTransfer(Long sourceId, Long destId, BigDecimal amount) {
        try {
            if (sourceId.equals(destId)) {
                throw new IllegalArgumentException("Source and destination accounts must be different");
            }

            AccountDto sourceAccount = accountClient.getAccount(sourceId);
            AccountDto destAccount = accountClient.getAccount(destId);

            BigDecimal exchangeRate = BigDecimal.ONE;
            BigDecimal convertedAmount = amount;

            if (!sourceAccount.getCurrencyCode().equals(destAccount.getCurrencyCode())) {
                exchangeRate = currencyClient.getExchangeRate(sourceAccount.getCurrencyCode(), destAccount.getCurrencyCode());
                convertedAmount = amount.multiply(exchangeRate);
            }

            // Perform transfer
            accountClient.debit(sourceId, amount);
            accountClient.credit(destId, convertedAmount);

            Transaction t = new Transaction();
            t.setType(TransactionType.TRANSFER);
            t.setSourceAccountId(sourceId);
            t.setDestinationAccountId(destId);
            t.setAmount(amount);
            t.setCurrency(sourceAccount.getCurrencyCode());
            t.setConvertedAmount(convertedAmount);
            t.setExchangeRate(exchangeRate);
            t.setStatus(TransactionStatus.COMPLETED);
            t.setTimestamp(LocalDateTime.now());

            Transaction saved = transactionRepository.save(t);
            logTransaction(saved);
            metrics.transferPerformed();
            return saved;
        } catch (RuntimeException e) {
            metrics.transactionFailed();
            throw e;
        }
    }

    private void logTransaction(Transaction t) {
        try {
            AuditLogDto auditLog = new AuditLogDto();
            auditLog.setEntityType("TRANSACTION");
            auditLog.setEntityId(t.getId());
            auditLog.setAction(t.getType().name());
            auditLog.setPerformedBy("system");

            Map<String, Object> details = new HashMap<>();
            details.put("amount", t.getAmount());
            details.put("currency", t.getCurrency());
            details.put("sourceAccountId", t.getSourceAccountId());
            details.put("destinationAccountId", t.getDestinationAccountId());

            auditLog.setDetails(objectMapper.writeValueAsString(details));
            auditLogMessageProducer.sendAuditLog(auditLog);
        } catch (Exception e) {
            log.warn("Failed to send audit log for transactionId={}", t.getId(), e);
        }
    }
}
