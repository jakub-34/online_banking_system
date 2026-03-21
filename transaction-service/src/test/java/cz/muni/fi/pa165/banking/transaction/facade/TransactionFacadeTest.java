package cz.muni.fi.pa165.banking.transaction.facade;

import cz.muni.fi.pa165.banking.transaction.api.DepositRequestDto;
import cz.muni.fi.pa165.banking.transaction.api.TransactionDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.mappers.TransactionMapper;
import cz.muni.fi.pa165.banking.transaction.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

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
    void createDeposit_callsServiceAndMapper() {
        DepositRequestDto dto = new DepositRequestDto();
        dto.setAccountId(1L);
        dto.setAmount(BigDecimal.TEN);

        Transaction transaction = new Transaction();
        TransactionDetailedViewDto viewDto = new TransactionDetailedViewDto();

        when(transactionService.createDeposit(1L, BigDecimal.TEN)).thenReturn(transaction);
        when(transactionMapper.mapToDetailedDto(transaction)).thenReturn(viewDto);

        TransactionDetailedViewDto result = transactionFacade.createDeposit(dto);

        assertNotNull(result);
        verify(transactionService).createDeposit(1L, BigDecimal.TEN);
        verify(transactionMapper).mapToDetailedDto(transaction);
    }
}

