package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.facade.ScheduledPaymentFacade;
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
class ScheduledPaymentRestControllerTest {

    @Mock
    private ScheduledPaymentFacade scheduledPaymentFacade;

    @InjectMocks
    private ScheduledPaymentRestController scheduledPaymentRestController;

    @Test
    void create_success() {
        ScheduledPaymentCreateDto request = new ScheduledPaymentCreateDto();
        request.setSourceAccountId(1L);
        request.setAmount(BigDecimal.TEN);

        ScheduledPaymentDetailedViewDto expected = new ScheduledPaymentDetailedViewDto();
        expected.setId(1L);
        when(scheduledPaymentFacade.create(request)).thenReturn(expected);

        ResponseEntity<ScheduledPaymentDetailedViewDto> response = scheduledPaymentRestController.create(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(scheduledPaymentFacade).create(request);
    }

    @Test
    void getScheduledPayment_success() {
        Long id = 1L;
        ScheduledPaymentDetailedViewDto expected = new ScheduledPaymentDetailedViewDto();
        expected.setId(id);
        when(scheduledPaymentFacade.findById(id)).thenReturn(expected);

        ResponseEntity<ScheduledPaymentDetailedViewDto> response = scheduledPaymentRestController.getScheduledPayment(id);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(scheduledPaymentFacade).findById(id);
    }

    @Test
    void getScheduledPaymentsForAccount_success() {
        Long accountId = 1L;
        List<ScheduledPaymentBasicViewDto> expected = List.of(new ScheduledPaymentBasicViewDto());
        when(scheduledPaymentFacade.findByAccountId(accountId)).thenReturn(expected);

        ResponseEntity<List<ScheduledPaymentBasicViewDto>> response = scheduledPaymentRestController.getScheduledPaymentsForAccount(accountId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(scheduledPaymentFacade).findByAccountId(accountId);
    }
}

