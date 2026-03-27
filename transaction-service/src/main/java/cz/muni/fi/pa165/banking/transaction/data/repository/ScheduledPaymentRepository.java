package cz.muni.fi.pa165.banking.transaction.data.repository;

import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;

import java.util.List;
import java.util.Optional;

public interface ScheduledPaymentRepository {
    Optional<ScheduledPayment> findById(Long id);
    List<ScheduledPayment> findAll();
    ScheduledPayment save(ScheduledPayment scheduledPayment);
    void deleteById(Long id);
    List<ScheduledPayment> findBySourceAccountId(Long accountId);
}

