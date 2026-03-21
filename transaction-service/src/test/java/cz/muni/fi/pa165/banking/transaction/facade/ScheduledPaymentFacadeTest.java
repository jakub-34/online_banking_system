package cz.muni.fi.pa165.banking.transaction.facade;

import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentCreateDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.mappers.ScheduledPaymentMapper;
import cz.muni.fi.pa165.banking.transaction.service.ScheduledPaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduledPaymentFacadeTest {

    @Mock
    private ScheduledPaymentService scheduledPaymentService;

    @Mock
    private ScheduledPaymentMapper scheduledPaymentMapper;

    @InjectMocks
    private ScheduledPaymentFacade scheduledPaymentFacade;

    @Test
    void create_callsServiceAndMapper() {
        ScheduledPaymentCreateDto dto = new ScheduledPaymentCreateDto();
        ScheduledPayment payment = new ScheduledPayment();
        ScheduledPayment createdPayment = new ScheduledPayment();
        ScheduledPaymentDetailedViewDto viewDto = new ScheduledPaymentDetailedViewDto();

        when(scheduledPaymentMapper.mapToEntity(dto)).thenReturn(payment);
        when(scheduledPaymentService.createScheduledPayment(payment)).thenReturn(createdPayment);
        when(scheduledPaymentMapper.mapToDetailedDto(createdPayment)).thenReturn(viewDto);

        ScheduledPaymentDetailedViewDto result = scheduledPaymentFacade.create(dto);

        assertNotNull(result);
        verify(scheduledPaymentMapper).mapToEntity(dto);
        verify(scheduledPaymentService).createScheduledPayment(payment);
        verify(scheduledPaymentMapper).mapToDetailedDto(createdPayment);
    }
}

