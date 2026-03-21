package cz.muni.fi.pa165.banking.transaction.facade;

import cz.muni.fi.pa165.banking.transaction.api.DepositRequestDto;
import cz.muni.fi.pa165.banking.transaction.api.TransactionBasicViewDto;
import cz.muni.fi.pa165.banking.transaction.api.TransactionDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.api.TransferRequestDto;
import cz.muni.fi.pa165.banking.transaction.api.WithdrawRequestDto;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.mappers.TransactionMapper;
import cz.muni.fi.pa165.banking.transaction.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionFacade {

    private final TransactionService transactionService;
    private final TransactionMapper transactionMapper;

    @Autowired
    public TransactionFacade(TransactionService transactionService, TransactionMapper transactionMapper) {
        this.transactionService = transactionService;
        this.transactionMapper = transactionMapper;
    }

    public TransactionDetailedViewDto createDeposit(DepositRequestDto dto) {
        Transaction transaction = transactionService.createDeposit(dto.getAccountId(), dto.getAmount());
        return transactionMapper.mapToDetailedDto(transaction);
    }

    public TransactionDetailedViewDto createWithdraw(WithdrawRequestDto dto) {
        Transaction transaction = transactionService.createWithdraw(dto.getAccountId(), dto.getAmount());
        return transactionMapper.mapToDetailedDto(transaction);
    }

    public TransactionDetailedViewDto createTransfer(TransferRequestDto dto) {
        Transaction transaction = transactionService.createTransfer(dto.getSourceAccountId(), dto.getDestinationAccountId(), dto.getAmount());
        return transactionMapper.mapToDetailedDto(transaction);
    }

    public TransactionDetailedViewDto findById(Long id) {
        Transaction transaction = transactionService.findById(id);
        return transactionMapper.mapToDetailedDto(transaction);
    }

    public List<TransactionBasicViewDto> getTransactionsForAccount(Long accountId) {
        List<Transaction> transactions = transactionService.getTransactionsForAccount(accountId);
        return transactionMapper.mapToBasicDtoList(transactions);
    }
}

