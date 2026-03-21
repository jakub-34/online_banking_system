package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.mappers.TransactionMapper;
import cz.muni.fi.pa165.banking.transaction.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionRestController {

    private final TransactionService transactionService;
    private final TransactionMapper transactionMapper;

    @Autowired
    public TransactionRestController(TransactionService transactionService, TransactionMapper transactionMapper) {
        this.transactionService = transactionService;
        this.transactionMapper = transactionMapper;
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionDetailedViewDto> deposit(@Valid @RequestBody DepositRequestDto dto) {
        Transaction transaction = transactionService.createDeposit(dto.getAccountId(), dto.getAmount());
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionMapper.mapToDetailedDto(transaction));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransactionDetailedViewDto> withdraw(@Valid @RequestBody WithdrawRequestDto dto) {
        Transaction transaction = transactionService.createWithdraw(dto.getAccountId(), dto.getAmount());
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionMapper.mapToDetailedDto(transaction));
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionDetailedViewDto> transfer(@Valid @RequestBody TransferRequestDto dto) {
        Transaction transaction = transactionService.createTransfer(dto.getSourceAccountId(), dto.getDestinationAccountId(), dto.getAmount());
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionMapper.mapToDetailedDto(transaction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionDetailedViewDto> getTransaction(@PathVariable Long id) {
        Transaction transaction = transactionService.findById(id);
        return ResponseEntity.ok(transactionMapper.mapToDetailedDto(transaction));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<TransactionBasicViewDto>> getTransactionsForAccount(@PathVariable Long accountId) {
        List<Transaction> transactions = transactionService.getTransactionsForAccount(accountId);
        return ResponseEntity.ok(transactionMapper.mapToBasicDtoList(transactions));
    }
}

