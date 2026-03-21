package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.facade.TransactionFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionRestControllerTest {

    @Mock
    private TransactionFacade transactionFacade;

    @InjectMocks
    private TransactionRestController transactionRestController;

    @Test
    void deposit_success() {
        DepositRequestDto request = new DepositRequestDto();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.TEN);

        TransactionDetailedViewDto expected = new TransactionDetailedViewDto();
        expected.setId(1L);
        when(transactionFacade.createDeposit(request)).thenReturn(expected);

        ResponseEntity<TransactionDetailedViewDto> response = transactionRestController.deposit(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(transactionFacade).createDeposit(request);
    }

    @Test
    void withdraw_success() {
        WithdrawRequestDto request = new WithdrawRequestDto();
        request.setAccountId(1L);
        request.setAmount(BigDecimal.TEN);

        TransactionDetailedViewDto expected = new TransactionDetailedViewDto();
        expected.setId(1L);
        when(transactionFacade.createWithdraw(request)).thenReturn(expected);

        ResponseEntity<TransactionDetailedViewDto> response = transactionRestController.withdraw(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(transactionFacade).createWithdraw(request);
    }

    @Test
    void transfer_success() {
        TransferRequestDto request = new TransferRequestDto();
        request.setSourceAccountId(1L);
        request.setDestinationAccountId(2L);
        request.setAmount(BigDecimal.TEN);

        TransactionDetailedViewDto expected = new TransactionDetailedViewDto();
        expected.setId(1L);
        when(transactionFacade.createTransfer(request)).thenReturn(expected);

        ResponseEntity<TransactionDetailedViewDto> response = transactionRestController.transfer(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(transactionFacade).createTransfer(request);
    }

    @Test
    void getTransaction_success() {
        Long id = 1L;
        TransactionDetailedViewDto expected = new TransactionDetailedViewDto();
        expected.setId(id);
        when(transactionFacade.findById(id)).thenReturn(expected);

        ResponseEntity<TransactionDetailedViewDto> response = transactionRestController.getTransaction(id);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(transactionFacade).findById(id);
    }

    @Test
    void getTransactionsForAccount_success() {
        Long accountId = 1L;
        List<TransactionBasicViewDto> expected = List.of(new TransactionBasicViewDto());
        when(transactionFacade.getTransactionsForAccount(accountId)).thenReturn(expected);

        ResponseEntity<List<TransactionBasicViewDto>> response = transactionRestController.getTransactionsForAccount(accountId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(transactionFacade).getTransactionsForAccount(accountId);
    }
}

