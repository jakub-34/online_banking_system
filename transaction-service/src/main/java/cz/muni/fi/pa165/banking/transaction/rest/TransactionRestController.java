package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.mappers.TransactionMapper;
import cz.muni.fi.pa165.banking.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
@Tag(name = "Transactions", description = "Operations related to financial transactions (deposit, withdraw, transfer)")
public class TransactionRestController {

    private final TransactionService transactionService;
    private final TransactionMapper transactionMapper;

    @Autowired
    public TransactionRestController(TransactionService transactionService, TransactionMapper transactionMapper) {
        this.transactionService = transactionService;
        this.transactionMapper = transactionMapper;
    }

    @Operation(summary = "Create a deposit", description = "Creates a deposit transaction for a specific account.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Deposit created successfully",
                    content = @Content(schema = @Schema(implementation = TransactionDetailedViewDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input or validation error"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    @PostMapping("/deposit")
    public ResponseEntity<TransactionDetailedViewDto> deposit(@Valid @RequestBody DepositRequestDto dto) {
        Transaction transaction = transactionService.createDeposit(dto.getAccountId(), dto.getAmount());
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionMapper.mapToDetailedDto(transaction));
    }

    @Operation(summary = "Create a withdrawal", description = "Creates a withdrawal transaction for a specific account.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Withdrawal created successfully",
                    content = @Content(schema = @Schema(implementation = TransactionDetailedViewDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input or insuficient funds"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    @PostMapping("/withdraw")
    public ResponseEntity<TransactionDetailedViewDto> withdraw(@Valid @RequestBody WithdrawRequestDto dto) {
        Transaction transaction = transactionService.createWithdraw(dto.getAccountId(), dto.getAmount());
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionMapper.mapToDetailedDto(transaction));
    }

    @Operation(summary = "Create a transfer", description = "Creates a transfer transaction between two accounts, potentially with currency conversion.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Transfer created successfully",
                    content = @Content(schema = @Schema(implementation = TransactionDetailedViewDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input or insuficient funds"),
            @ApiResponse(responseCode = "404", description = "Source or destination account not found"),
            @ApiResponse(responseCode = "500", description = "Currency service unavailable")
    })
    @PostMapping("/transfer")
    public ResponseEntity<TransactionDetailedViewDto> transfer(@Valid @RequestBody TransferRequestDto dto) {
        Transaction transaction = transactionService.createTransfer(dto.getSourceAccountId(), dto.getDestinationAccountId(), dto.getAmount());
        return ResponseEntity.status(HttpStatus.CREATED).body(transactionMapper.mapToDetailedDto(transaction));
    }

    @Operation(summary = "Get transaction by ID", description = "Retrieves details of a specific transaction.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Transaction found",
                    content = @Content(schema = @Schema(implementation = TransactionDetailedViewDto.class))),
            @ApiResponse(responseCode = "404", description = "Transaction not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<TransactionDetailedViewDto> getTransaction(@PathVariable Long id) {
        Transaction transaction = transactionService.findById(id);
        return ResponseEntity.ok(transactionMapper.mapToDetailedDto(transaction));
    }

    @Operation(summary = "Get transactions for account", description = "Retrieves all transactions (incoming and outgoing) for a specific account.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of transactions found"),
            @ApiResponse(responseCode = "404", description = "Account not found (if validated)")
    })
    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<TransactionBasicViewDto>> getTransactionsForAccount(@PathVariable Long accountId) {
        List<Transaction> transactions = transactionService.getTransactionsForAccount(accountId);
        return ResponseEntity.ok(transactionMapper.mapToBasicDtoList(transactions));
    }
}
