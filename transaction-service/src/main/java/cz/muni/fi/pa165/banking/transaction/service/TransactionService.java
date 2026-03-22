package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionStatus;
import cz.muni.fi.pa165.banking.transaction.data.enums.TransactionType;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import cz.muni.fi.pa165.banking.transaction.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountClient accountClient;
    private final CurrencyClient currencyClient;

    @Autowired
    public TransactionService(TransactionRepository transactionRepository, AccountClient accountClient, CurrencyClient currencyClient) {
        this.transactionRepository = transactionRepository;
        this.accountClient = accountClient;
        this.currencyClient = currencyClient;
    }

    public Transaction findById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + id));
    }

    public List<Transaction> getTransactionsForAccount(Long accountId) {
        List<Transaction> outgoing = transactionRepository.findBySourceAccountId(accountId);
        List<Transaction> incoming = transactionRepository.findByDestinationAccountId(accountId);
        return Stream.concat(outgoing.stream(), incoming.stream())
                .sorted(Comparator.comparing(Transaction::getTimestamp).reversed())
                .collect(Collectors.toList());
    }

    public Transaction createDeposit(Long accountId, BigDecimal amount) {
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
        return transactionRepository.save(t);
    }

    public Transaction createWithdraw(Long accountId, BigDecimal amount) {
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
        return transactionRepository.save(t);
    }

    public Transaction createTransfer(Long sourceId, Long destId, BigDecimal amount) {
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
        
        // TODO: Call Audit Service
        
        return transactionRepository.save(t);
    }
}


