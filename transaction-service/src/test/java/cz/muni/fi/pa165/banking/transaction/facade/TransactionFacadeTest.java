package cz.muni.fi.pa165.banking.transaction.facade;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.mappers.TransactionMapper;
import cz.muni.fi.pa165.banking.transaction.service.TransactionService;
import cz.muni.fi.pa165.banking.transaction.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionFacadeTest {

    @Mock
    private TransactionService transactionService;

    @Mock
    private TransactionMapper transactionMapper;

    @InjectMocks
    private TransactionFacade transactionFacade;

    @Test
    void createDeposit_success() {
        DepositRequestDto dto = TestDataFactory.createDepositRequestDto();
        Transaction transaction = TestDataFactory.createDepositTransaction();
        TransactionDetailedViewDto viewDto = TestDataFactory.createTransactionDetailedViewDto();

        when(transactionService.createDeposit(dto.getAccountId(), dto.getAmount())).thenReturn(transaction);
        when(transactionMapper.mapToDetailedDto(transaction)).thenReturn(viewDto);

        TransactionDetailedViewDto result = transactionFacade.createDeposit(dto);

        assertNotNull(result);
        assertEquals(viewDto, result);
        verify(transactionService).createDeposit(dto.getAccountId(), dto.getAmount());
    }
    
    @Test
    void createWithdraw_success() {
        WithdrawRequestDto dto = TestDataFactory.createWithdrawRequestDto();
        Transaction transaction = TestDataFactory.createWithdrawTransaction();
        TransactionDetailedViewDto viewDto = TestDataFactory.createTransactionDetailedViewDto();

        when(transactionService.createWithdraw(dto.getAccountId(), dto.getAmount())).thenReturn(transaction);
        when(transactionMapper.mapToDetailedDto(transaction)).thenReturn(viewDto);

        TransactionDetailedViewDto result = transactionFacade.createWithdraw(dto);

        assertNotNull(result);
        assertEquals(viewDto, result);
        verify(transactionService).createWithdraw(dto.getAccountId(), dto.getAmount());
    }
    
    @Test
    void createTransfer_success() {
        TransferRequestDto dto = TestDataFactory.createTransferRequestDto();
        Transaction transaction = TestDataFactory.createTransferTransaction();
        TransactionDetailedViewDto viewDto = TestDataFactory.createTransactionDetailedViewDto();

        when(transactionService.createTransfer(dto.getSourceAccountId(), dto.getDestinationAccountId(), dto.getAmount()))
                .thenReturn(transaction);
        when(transactionMapper.mapToDetailedDto(transaction)).thenReturn(viewDto);

        TransactionDetailedViewDto result = transactionFacade.createTransfer(dto);

        assertNotNull(result);
        assertEquals(viewDto, result);
        verify(transactionService).createTransfer(dto.getSourceAccountId(), dto.getDestinationAccountId(), dto.getAmount());
    }

    @Test
    void findById_success() {
        Transaction transaction = TestDataFactory.createDepositTransaction();
        TransactionDetailedViewDto viewDto = TestDataFactory.createTransactionDetailedViewDto();
        
        when(transactionService.findById(100L)).thenReturn(transaction);
        when(transactionMapper.mapToDetailedDto(transaction)).thenReturn(viewDto);

        TransactionDetailedViewDto result = transactionFacade.findById(100L);

        assertEquals(viewDto, result);
    }
    
    @Test
    void getTransactionsForAccount_success() {
        Transaction transaction = TestDataFactory.createDepositTransaction();
        TransactionBasicViewDto basicDto = new TransactionBasicViewDto();
        List<Transaction> transactions = List.of(transaction);
        List<TransactionBasicViewDto> basicDtos = List.of(basicDto);

        when(transactionService.getTransactionsForAccount(1L)).thenReturn(transactions);
        when(transactionMapper.mapToBasicDtoList(transactions)).thenReturn(basicDtos);

        List<TransactionBasicViewDto> result = transactionFacade.getTransactionsForAccount(1L);

        assertEquals(1, result.size());
        assertEquals(basicDto, result.get(0));
    }

    @Test
    void getTransactionsForAccount_empty_returnsEmptyList() {
        when(transactionService.getTransactionsForAccount(99L)).thenReturn(List.of());
        when(transactionMapper.mapToBasicDtoList(List.of())).thenReturn(List.of());

        List<TransactionBasicViewDto> result = transactionFacade.getTransactionsForAccount(99L);

        assertEquals(0, result.size());
        verify(transactionService).getTransactionsForAccount(99L);
    }

    @Test
    void createTransfer_propagatesServiceException() {
        TransferRequestDto dto = TestDataFactory.createTransferRequestDto();
        when(transactionService.createTransfer(dto.getSourceAccountId(), dto.getDestinationAccountId(), dto.getAmount()))
                .thenThrow(new IllegalArgumentException("Source and destination must differ"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> transactionFacade.createTransfer(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Source and destination");
    }
}


