package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduledPaymentServiceTest {

    @Mock
    private ScheduledPaymentRepository scheduledPaymentRepository;

    @Mock
    private TransactionService transactionService;

    @Mock
    private AccountClient accountClient;

    @InjectMocks
    private ScheduledPaymentService scheduledPaymentService;

    @Test
    void createScheduledPayment_setsDefaults() {
        ScheduledPayment payment = new ScheduledPayment();
        payment.setRecurrence(Recurrence.MONTHLY);

        when(scheduledPaymentRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        ScheduledPayment result = scheduledPaymentService.createScheduledPayment(payment);

        assertEquals(ScheduledPaymentStatus.ACTIVE, result.getStatus());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getNextExecutionDate());
    }

    @Test
    void executeDuePayments_executesAndReschedules() {
        ScheduledPayment payment = new ScheduledPayment();
        payment.setId(1L);
        payment.setSourceAccountId(10L);
        payment.setDestinationAccountId(20L);
        payment.setAmount(BigDecimal.TEN);
        payment.setRecurrence(Recurrence.DAILY);
        payment.setStatus(ScheduledPaymentStatus.ACTIVE);
        payment.setNextExecutionDate(LocalDate.now()); // Due today

        when(scheduledPaymentRepository.findAll()).thenReturn(List.of(payment));
        when(accountClient.isActive(10L)).thenReturn(true);
        when(scheduledPaymentRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        scheduledPaymentService.executeDuePayments();

        // Verify transaction created
        verify(transactionService).createTransfer(10L, 20L, BigDecimal.TEN);
        // Verify rescheduled
        assertEquals(LocalDate.now().plusDays(1), payment.getNextExecutionDate());
        assertNotNull(payment.getLastExecutedAt());
    }

    @Test
    void executeDuePayments_skipsFrozenAccount() {
        ScheduledPayment payment = new ScheduledPayment();
        payment.setSourceAccountId(10L);
        payment.setNextExecutionDate(LocalDate.now());
        payment.setStatus(ScheduledPaymentStatus.ACTIVE);

        when(scheduledPaymentRepository.findAll()).thenReturn(List.of(payment));
        when(accountClient.isActive(10L)).thenReturn(false);

        scheduledPaymentService.executeDuePayments();

        verify(transactionService, never()).createTransfer(any(), any(), any());
        // Date not updated
        assertEquals(LocalDate.now(), payment.getNextExecutionDate());
    }
}


