package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.enums.ScheduledPaymentStatus;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ScheduledPaymentRepository extends JpaRepository<ScheduledPayment, Long> {
    List<ScheduledPayment> findBySourceAccountIdOrderByNextExecutionDateAsc(Long accountId);

    List<ScheduledPayment> findByStatusAndNextExecutionDateLessThanEqual(ScheduledPaymentStatus status, LocalDate date);
    List<ScheduledPayment> findByStatus(ScheduledPaymentStatus status);
}

