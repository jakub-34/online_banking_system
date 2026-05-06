package cz.muni.fi.pa165.banking.transaction.service;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.dto.AccountDto;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.metrics.TransactionMetricsService;
import cz.muni.fi.pa165.banking.transaction.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    @Mock
    private AuditLogMessageProducer auditLogMessageProducer;

    @Mock
    private TransactionMetricsService metrics;

    @InjectMocks
    private ScheduledPaymentService scheduledPaymentService;

    @Test
    void createScheduledPayment_setsDefaults() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        payment.setId(null);
        payment.setStatus(null); // Clear defaults
        payment.setNextExecutionDate(null);
        AccountDto sourceAccount = TestDataFactory.createAccountDto(1L, "CZK", TestDataFactory.AMOUNT_1000, "ACTIVE");
        AccountDto destinationAccount = TestDataFactory.createAccountDto(2L, "CZK", TestDataFactory.AMOUNT_1000, "ACTIVE");

        when(accountClient.getAccount(payment.getSourceAccountId())).thenReturn(sourceAccount);
        when(accountClient.getAccount(payment.getDestinationAccountId())).thenReturn(destinationAccount);
        when(scheduledPaymentRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        ScheduledPayment result = scheduledPaymentService.createScheduledPayment(payment);

        assertEquals(ScheduledPaymentStatus.ACTIVE, result.getStatus());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getNextExecutionDate());
        verify(accountClient).getAccount(payment.getSourceAccountId());
        verify(accountClient).getAccount(payment.getDestinationAccountId());
        verify(auditLogMessageProducer).sendAuditLog(any());
    }

    @Test
    void createScheduledPayment_pastDate_correctedToToday() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        payment.setNextExecutionDate(LocalDate.now().minusDays(5)); // Past date
        AccountDto sourceAccount = TestDataFactory.createAccountDto(1L, "CZK", TestDataFactory.AMOUNT_1000, "ACTIVE");
        AccountDto destinationAccount = TestDataFactory.createAccountDto(2L, "CZK", TestDataFactory.AMOUNT_1000, "ACTIVE");

        when(accountClient.getAccount(payment.getSourceAccountId())).thenReturn(sourceAccount);
        when(accountClient.getAccount(payment.getDestinationAccountId())).thenReturn(destinationAccount);
        when(scheduledPaymentRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        ScheduledPayment result = scheduledPaymentService.createScheduledPayment(payment);

        assertEquals(LocalDate.now(), result.getNextExecutionDate());
    }
    
    @Test
    void findById_success() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        when(scheduledPaymentRepository.findById(200L)).thenReturn(Optional.of(payment));
        
        ScheduledPayment result = scheduledPaymentService.findById(200L);
        
        assertEquals(200L, result.getId());
    }

    @Test
    void executeDuePayments_executesAndReschedules() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        payment.setRecurrence(Recurrence.DAILY);
        payment.setNextExecutionDate(LocalDate.now()); // Due today

        when(scheduledPaymentRepository.findByStatusAndNextExecutionDateLessThanEqual(ScheduledPaymentStatus.ACTIVE, LocalDate.now()))
                .thenReturn(List.of(payment));
        when(accountClient.isActive(payment.getSourceAccountId())).thenReturn(true);
        when(scheduledPaymentRepository.save(any())).thenAnswer(i -> i.getArguments()[0]);

        scheduledPaymentService.executeDuePayments();

        // Verify transaction created
        verify(transactionService).createTransfer(payment.getSourceAccountId(), payment.getDestinationAccountId(), payment.getAmount());
        // Verify rescheduled
        assertEquals(LocalDate.now().plusDays(1), payment.getNextExecutionDate());
        assertNotNull(payment.getLastExecutedAt());
    }

    @Test
    void executeDuePayments_skipsFrozenAccount() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        payment.setNextExecutionDate(LocalDate.now());

        when(scheduledPaymentRepository.findByStatusAndNextExecutionDateLessThanEqual(ScheduledPaymentStatus.ACTIVE, LocalDate.now()))
                .thenReturn(List.of(payment));
        when(accountClient.isActive(payment.getSourceAccountId())).thenReturn(false);

        scheduledPaymentService.executeDuePayments();

        verify(transactionService, never()).createTransfer(any(), any(), any());
        // Date not updated
        assertEquals(LocalDate.now(), payment.getNextExecutionDate());
    }

    @Test
    void executeDuePayments_failure_incrementsCounterAndFails() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        payment.setNextExecutionDate(LocalDate.now());
        payment.setFailureCount(2); // Already failed twice

        when(scheduledPaymentRepository.findByStatusAndNextExecutionDateLessThanEqual(ScheduledPaymentStatus.ACTIVE, LocalDate.now()))
                .thenReturn(List.of(payment));
        when(accountClient.isActive(payment.getSourceAccountId())).thenReturn(true);
        // Simulate failure in transaction creation
        doThrow(new RuntimeException("Payment failed")).when(transactionService).createTransfer(any(), any(), any());

        scheduledPaymentService.executeDuePayments();

        assertEquals(3, payment.getFailureCount());
        assertEquals(ScheduledPaymentStatus.FAILED, payment.getStatus());
        verify(scheduledPaymentRepository).save(payment);
        verify(auditLogMessageProducer).sendAuditLog(any());
    }
    
    @Test
    void executeDuePayments_weeklyRecurrence_calculatesCorrectNextDate() {
        ScheduledPayment payment = TestDataFactory.createScheduledPayment();
        payment.setRecurrence(Recurrence.WEEKLY);
        payment.setNextExecutionDate(LocalDate.now());

        when(scheduledPaymentRepository.findByStatusAndNextExecutionDateLessThanEqual(ScheduledPaymentStatus.ACTIVE, LocalDate.now()))
                .thenReturn(List.of(payment));
        when(accountClient.isActive(payment.getSourceAccountId())).thenReturn(true);

        scheduledPaymentService.executeDuePayments();

        assertEquals(LocalDate.now().plusWeeks(1), payment.getNextExecutionDate());
    }
}
