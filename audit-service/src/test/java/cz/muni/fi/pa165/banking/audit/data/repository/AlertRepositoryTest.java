package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.enums.AlertSeverity;
import cz.muni.fi.pa165.banking.audit.data.enums.AlertStatus;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
public class AlertRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private AlertRepository alertRepository;

    @Test
    public void testFindByStatus() {
        Alert alert = new Alert();
        alert.setRuleType("SUSPICIOUS_LOGIN");
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setAccountId(100L);
        alert.setStatus(AlertStatus.RESOLVED);
        entityManager.persistAndFlush(alert);

        List<Alert> results = alertRepository.findByStatus(AlertStatus.RESOLVED);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getRuleType()).isEqualTo("SUSPICIOUS_LOGIN");
    }

    @Test
    public void countByStatus_returnsNumberOfMatchingAlerts() {
        Alert openAlert = new Alert();
        openAlert.setRuleType("MULTIPLE_FAILURES");
        openAlert.setSeverity(AlertSeverity.MEDIUM);
        openAlert.setAccountId(101L);
        openAlert.setStatus(AlertStatus.OPEN);
        entityManager.persist(openAlert);

        Alert resolvedAlert = new Alert();
        resolvedAlert.setRuleType("LARGE_TRANSFER");
        resolvedAlert.setSeverity(AlertSeverity.HIGH);
        resolvedAlert.setAccountId(202L);
        resolvedAlert.setStatus(AlertStatus.RESOLVED);
        entityManager.persist(resolvedAlert);

        entityManager.flush();

        long openCount = alertRepository.countByStatus(AlertStatus.OPEN);

        assertThat(openCount).isEqualTo(1);
    }

    @Test
    public void testFindBySeverityOrderByCreatedAtDesc() {
        Alert olderAlert = new Alert();
        olderAlert.setRuleType("LARGE_TRANSFER");
        olderAlert.setSeverity(AlertSeverity.HIGH);
        olderAlert.setAccountId(200L);
        olderAlert.setCreatedAt(LocalDateTime.now().minusDays(2));
        entityManager.persist(olderAlert);

        Alert newerAlert = new Alert();
        newerAlert.setRuleType("MULTIPLE_FAILURES");
        newerAlert.setSeverity(AlertSeverity.HIGH);
        newerAlert.setAccountId(300L);
        newerAlert.setCreatedAt(LocalDateTime.now());
        entityManager.persist(newerAlert);
        
        entityManager.flush();

        List<Alert> results = alertRepository.findBySeverityOrderByCreatedAtDesc(AlertSeverity.HIGH);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getAccountId()).isEqualTo(300L);
        assertThat(results.get(1).getAccountId()).isEqualTo(200L);
    }

	@Test
    public void save_validAlert_persistsAndGeneratesId() {
        Alert alert = new Alert();
        alert.setRuleType("UNUSUAL_ACTIVITY");
        alert.setSeverity(AlertSeverity.LOW);
        alert.setAccountId(404L);
        alert.setStatus(AlertStatus.OPEN);

        Alert saved = alertRepository.save(alert);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getRuleType()).isEqualTo("UNUSUAL_ACTIVITY");
    }

    @Test
    public void findById_existingAlert_returnsAlert() {
        Alert alert = new Alert();
        alert.setRuleType("LOGIN_FAILED");
        alert.setSeverity(AlertSeverity.MEDIUM);
        alert.setAccountId(505L);
        alert.setStatus(AlertStatus.OPEN);
        Alert saved = entityManager.persistAndFlush(alert);

        var found = alertRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getAccountId()).isEqualTo(505L);
    }

    @Test
    public void deleteById_existingAlert_removesAlert() {
        Alert alert = new Alert();
        alert.setRuleType("FRAUD_DETECTED");
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setAccountId(999L);
        alert.setStatus(AlertStatus.OPEN);
        Alert saved = entityManager.persistAndFlush(alert);

        alertRepository.deleteById(saved.getId());

        assertThat(alertRepository.findById(saved.getId())).isEmpty();
    }
}
