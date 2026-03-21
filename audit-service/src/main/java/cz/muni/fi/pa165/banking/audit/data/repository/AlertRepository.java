package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import java.util.List;
import java.util.Optional;

public interface AlertRepository {
	
	Optional<Alert> findById(Long id);
    List<Alert> findAll();
    Alert save(Alert alert);
    
    List<Alert> findByStatus(AlertStatus status);
}
