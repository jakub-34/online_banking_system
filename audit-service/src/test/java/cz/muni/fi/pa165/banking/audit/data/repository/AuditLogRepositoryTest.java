package cz.muni.fi.pa165.banking.audit.data.repository;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
public class AuditLogRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    public void testFindByEntityIdAndEntityType() {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(10L);
        log.setAction("CREATE");
        log.setPerformedBy("admin");
        log.setDetails("Account created");
        entityManager.persistAndFlush(log);

        List<AuditLog> results = auditLogRepository.findByEntityIdAndEntityType(10L, EntityType.ACCOUNT);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getAction()).isEqualTo("CREATE");
    }

    @Test
    public void testFindByEntityTypeOrderByTimestampDesc() throws InterruptedException {
        AuditLog oldLog = new AuditLog();
        oldLog.setEntityType(EntityType.TRANSACTION);
        oldLog.setEntityId(1L);
        oldLog.setAction("CREATE");
        oldLog.setPerformedBy("user");
        oldLog.setTimestamp(LocalDateTime.now().minusDays(1));
        entityManager.persist(oldLog);

        AuditLog newLog = new AuditLog();
        newLog.setEntityType(EntityType.TRANSACTION);
        newLog.setEntityId(2L);
        newLog.setAction("UPDATE");
        newLog.setPerformedBy("user");
        newLog.setTimestamp(LocalDateTime.now());
        entityManager.persist(newLog);
        
        entityManager.flush();

        List<AuditLog> results = auditLogRepository.findByEntityTypeOrderByTimestampDesc(EntityType.TRANSACTION);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getEntityId()).isEqualTo(2L);
        assertThat(results.get(1).getEntityId()).isEqualTo(1L);
    }

    @Test
    public void testFindByTimestampAfter() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(2);
        
        AuditLog oldLog = new AuditLog();
        oldLog.setEntityType(EntityType.CUSTOMER);
        oldLog.setEntityId(5L);
        oldLog.setAction("DELETE");
        oldLog.setPerformedBy("system");
        oldLog.setTimestamp(LocalDateTime.now().minusDays(5));
        entityManager.persist(oldLog);

        AuditLog recentLog = new AuditLog();
        recentLog.setEntityType(EntityType.CUSTOMER);
        recentLog.setEntityId(6L);
        recentLog.setAction("CREATE");
        recentLog.setPerformedBy("system");
        recentLog.setTimestamp(LocalDateTime.now().minusDays(1));
        entityManager.persist(recentLog);
        
        entityManager.flush();

        List<AuditLog> results = auditLogRepository.findByTimestampAfter(cutoff);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getEntityId()).isEqualTo(6L);
    }

    @Test
    public void findReportLogs_filtersTransactionLogsByAccountInDetails() {
        LocalDateTime now = LocalDateTime.now();

        AuditLog matching = new AuditLog();
        matching.setEntityType(EntityType.TRANSACTION);
        matching.setEntityId(3002L);
        matching.setAction("TRANSFER");
        matching.setPerformedBy("transaction-service");
        matching.setTimestamp(now);
        matching.setDetails("{\"amount\":1250.00,\"currency\":\"CZK\",\"sourceAccountId\":1001,\"destinationAccountId\":2001}");
        entityManager.persist(matching);

        AuditLog unrelated = new AuditLog();
        unrelated.setEntityType(EntityType.TRANSACTION);
        unrelated.setEntityId(3003L);
        unrelated.setAction("TRANSFER");
        unrelated.setPerformedBy("transaction-service");
        unrelated.setTimestamp(now);
        unrelated.setDetails("{\"amount\":300.00,\"currency\":\"EUR\",\"sourceAccountId\":2002,\"destinationAccountId\":2003}");
        entityManager.persist(unrelated);

        entityManager.flush();

        List<AuditLog> results = auditLogRepository.findReportLogs(
                now.minusDays(1),
                1001L,
                "%\"sourceAccountId\":1001,%",
                "%\"sourceAccountId\":1001}%",
                "%\"destinationAccountId\":1001,%",
                "%\"destinationAccountId\":1001}%");

        assertThat(results).containsExactly(matching);
    }

	@Test
    public void save_validLog_persistsAndGeneratesId() {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.SYSTEM);
        log.setEntityId(0L);
        log.setAction("STARTUP");
        log.setPerformedBy("system");
        log.setDetails("System started");

        AuditLog saved = auditLogRepository.save(log);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getAction()).isEqualTo("STARTUP");
    }

    @Test
    public void findById_existingLog_returnsLog() {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.ACCOUNT);
        log.setEntityId(1L);
        log.setAction("UPDATE");
        log.setPerformedBy("user");
        AuditLog saved = entityManager.persistAndFlush(log);

        var found = auditLogRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getAction()).isEqualTo("UPDATE");
    }

    @Test
    public void deleteById_existingLog_removesLog() {
        AuditLog log = new AuditLog();
        log.setEntityType(EntityType.TRANSACTION);
        log.setEntityId(5L);
        log.setAction("FAIL");
        log.setPerformedBy("system");
        AuditLog saved = entityManager.persistAndFlush(log);

        auditLogRepository.deleteById(saved.getId());

        assertThat(auditLogRepository.findById(saved.getId())).isEmpty();
    }
}
