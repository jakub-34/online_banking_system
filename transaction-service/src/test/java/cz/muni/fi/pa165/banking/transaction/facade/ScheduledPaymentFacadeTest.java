package cz.muni.fi.pa165.banking.transaction.facade;

import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentCreateDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentBasicViewDto;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.mappers.ScheduledPaymentMapper;
import cz.muni.fi.pa165.banking.transaction.service.ScheduledPaymentService;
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
class ScheduledPaymentFacadeTest {

    @Mock
    private ScheduledPaymentService scheduledPaymentService;

    @Mock
    private ScheduledPaymentMapper scheduledPaymentMapper;

    @InjectMocks
    private ScheduledPaymentFacade scheduledPaymentFacade;

    @Test
    void create_success() {
        ScheduledPaymentCreateDto dto = TestDataFactory.createScheduledPaymentCreateDto();
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        ScheduledPaymentDetailedViewDto viewDto = TestDataFactory.createScheduledPaymentDetailedViewDto();

        when(scheduledPaymentMapper.mapToEntity(dto)).thenReturn(payment);
        when(scheduledPaymentService.createScheduledPayment(payment)).thenReturn(payment);
        when(scheduledPaymentMapper.mapToDetailedDto(payment)).thenReturn(viewDto);

        ScheduledPaymentDetailedViewDto result = scheduledPaymentFacade.create(dto);

        assertNotNull(result);
        assertEquals(viewDto, result);
        verify(scheduledPaymentMapper).mapToEntity(dto);
        verify(scheduledPaymentService).createScheduledPayment(payment);
    }
    
    @Test
    void findById_success() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        ScheduledPaymentDetailedViewDto viewDto = TestDataFactory.createScheduledPaymentDetailedViewDto();
        
        when(scheduledPaymentService.findById(200L)).thenReturn(payment);
        when(scheduledPaymentMapper.mapToDetailedDto(payment)).thenReturn(viewDto);

        ScheduledPaymentDetailedViewDto result = scheduledPaymentFacade.findById(200L);

        assertEquals(viewDto, result);
    }
    
    @Test
    void findByAccountId_success() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        ScheduledPaymentBasicViewDto basicDto = new ScheduledPaymentBasicViewDto();
        List<ScheduledPayment> payments = List.of(payment);
        List<ScheduledPaymentBasicViewDto> basicDtos = List.of(basicDto);

        when(scheduledPaymentService.findByAccountId(1L)).thenReturn(payments);
        when(scheduledPaymentMapper.mapToBasicDtoList(payments)).thenReturn(basicDtos);

        List<ScheduledPaymentBasicViewDto> result = scheduledPaymentFacade.findByAccountId(1L);

        assertEquals(1, result.size());
        assertEquals(basicDto, result.get(0));
    }

    @Test
    void findByAccountId_empty_returnsEmptyList() {
        when(scheduledPaymentService.findByAccountId(99L)).thenReturn(List.of());
        when(scheduledPaymentMapper.mapToBasicDtoList(List.of())).thenReturn(List.of());

        List<ScheduledPaymentBasicViewDto> result = scheduledPaymentFacade.findByAccountId(99L);

        assertEquals(0, result.size());
    }

    @Test
    void create_propagatesServiceException() {
        ScheduledPaymentCreateDto dto = TestDataFactory.createScheduledPaymentCreateDto();
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        when(scheduledPaymentMapper.mapToEntity(dto)).thenReturn(payment);
        when(scheduledPaymentService.createScheduledPayment(payment))
                .thenThrow(new IllegalStateException("Account inactive"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> scheduledPaymentFacade.create(dto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Account inactive");
    }
}

