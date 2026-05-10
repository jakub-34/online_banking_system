package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.enums.Recurrence;
import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class ScheduledPaymentRepositoryTest {

    @Autowired
    private ScheduledPaymentRepository scheduledPaymentRepository;

    @Test
    void findByStatus_returnsOnlyPaymentsWithRequestedStatus() {
        ScheduledPayment active1 = scheduledPayment(10L, 20L, LocalDate.now().plusDays(1), ScheduledPaymentStatus.ACTIVE);
        ScheduledPayment active2 = scheduledPayment(10L, 21L, LocalDate.now().plusDays(2), ScheduledPaymentStatus.ACTIVE);
        ScheduledPayment failed = scheduledPayment(10L, 22L, LocalDate.now().plusDays(3), ScheduledPaymentStatus.FAILED);

        scheduledPaymentRepository.saveAll(List.of(active1, active2, failed));

        List<ScheduledPayment> result = scheduledPaymentRepository.findByStatus(ScheduledPaymentStatus.ACTIVE);

        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(p -> p.getStatus() == ScheduledPaymentStatus.ACTIVE));
    }

    @Test
    void findBySourceAccountIdOrderByNextExecutionDateAsc_returnsSortedPaymentsForAccount() {
        ScheduledPayment later = scheduledPayment(10L, 20L, LocalDate.now().plusDays(5), ScheduledPaymentStatus.ACTIVE);
        ScheduledPayment sooner = scheduledPayment(10L, 21L, LocalDate.now().plusDays(1), ScheduledPaymentStatus.ACTIVE);
        ScheduledPayment otherAccount = scheduledPayment(11L, 22L, LocalDate.now().plusDays(2), ScheduledPaymentStatus.ACTIVE);

        scheduledPaymentRepository.saveAll(List.of(later, sooner, otherAccount));

        List<ScheduledPayment> result = scheduledPaymentRepository.findBySourceAccountIdOrderByNextExecutionDateAsc(10L);

        assertEquals(2, result.size());
        assertEquals(21L, result.get(0).getDestinationAccountId());
        assertEquals(20L, result.get(1).getDestinationAccountId());
    }

    @Test
    void findByStatusAndNextExecutionDateLessThanEqual_returnsDueActivePayments() {
        ScheduledPayment dueActive = scheduledPayment(1L, 2L, LocalDate.now(), ScheduledPaymentStatus.ACTIVE);
        ScheduledPayment futureActive = scheduledPayment(1L, 3L, LocalDate.now().plusDays(3), ScheduledPaymentStatus.ACTIVE);
        ScheduledPayment dueFailed = scheduledPayment(1L, 4L, LocalDate.now().minusDays(1), ScheduledPaymentStatus.FAILED);

        scheduledPaymentRepository.saveAll(List.of(dueActive, futureActive, dueFailed));

        List<ScheduledPayment> result = scheduledPaymentRepository.findByStatusAndNextExecutionDateLessThanEqual(
                ScheduledPaymentStatus.ACTIVE,
                LocalDate.now());

        assertEquals(1, result.size());
        assertEquals(ScheduledPaymentStatus.ACTIVE, result.get(0).getStatus());
        assertEquals(2L, result.get(0).getDestinationAccountId());
    }

    private ScheduledPayment scheduledPayment(Long sourceAccountId,
                                              Long destinationAccountId,
                                              LocalDate nextExecutionDate,
                                              ScheduledPaymentStatus status) {
        ScheduledPayment scheduledPayment = new ScheduledPayment();
        scheduledPayment.setSourceAccountId(sourceAccountId);
        scheduledPayment.setDestinationAccountId(destinationAccountId);
        scheduledPayment.setAmount(new BigDecimal("50.00"));
        scheduledPayment.setRecurrence(Recurrence.MONTHLY);
        scheduledPayment.setNextExecutionDate(nextExecutionDate);
        scheduledPayment.setStatus(status);
        scheduledPayment.setCreatedAt(LocalDateTime.now());
        scheduledPayment.setFailureCount(0);
        return scheduledPayment;
    }

    @Test
    void save_assignsGeneratedId() {
        ScheduledPayment payment = scheduledPaymentRepository.save(
                scheduledPayment(1L, 2L, LocalDate.now().plusDays(1), ScheduledPaymentStatus.ACTIVE));

        org.assertj.core.api.Assertions.assertThat(payment.getId()).isNotNull();
    }

    @Test
    void findById_existing_returnsPresent() {
        ScheduledPayment saved = scheduledPaymentRepository.save(
                scheduledPayment(1L, 2L, LocalDate.now().plusDays(2), ScheduledPaymentStatus.ACTIVE));

        org.assertj.core.api.Assertions.assertThat(scheduledPaymentRepository.findById(saved.getId())).isPresent();
    }

    @Test
    void deleteAllInBatch_emptiesTable() {
        scheduledPaymentRepository.save(scheduledPayment(1L, 2L, LocalDate.now().plusDays(1), ScheduledPaymentStatus.ACTIVE));
        scheduledPaymentRepository.save(scheduledPayment(3L, 4L, LocalDate.now().plusDays(3), ScheduledPaymentStatus.PAUSED));

        scheduledPaymentRepository.deleteAllInBatch();

        org.assertj.core.api.Assertions.assertThat(scheduledPaymentRepository.count()).isZero();
    }
}

