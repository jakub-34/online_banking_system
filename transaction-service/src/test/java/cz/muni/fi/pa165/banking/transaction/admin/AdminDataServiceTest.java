package cz.muni.fi.pa165.banking.transaction.admin;

import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.data.model.Transaction;
import cz.muni.fi.pa165.banking.transaction.data.repository.ScheduledPaymentRepository;
import cz.muni.fi.pa165.banking.transaction.data.repository.TransactionRepository;
import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.util.TestSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AdminDataServiceTest {

    @Autowired
    private AdminDataService adminDataService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private ScheduledPaymentRepository scheduledPaymentRepository;

    // JMS auto-config is excluded in the test profile (see test/resources/application.yml),
    // so the JMS-using collaborators are mocked here just so the context can wire up.
    @MockitoBean
    private AuditLogMessageProducer auditLogMessageProducer;

    @MockitoBean
    private AccountClient accountClient;

    @MockitoBean
    private CurrencyClient currencyClient;

    @Test
    void clear_removesAllRows() {
        adminDataService.clear();

        assertThat(transactionRepository.count()).isZero();
        assertThat(scheduledPaymentRepository.count()).isZero();
    }

    @Test
    void reseed_producesDeterministicDataset() {
        adminDataService.reseed();

        List<Transaction> transactions = transactionRepository.findAll();
        List<ScheduledPayment> payments = scheduledPaymentRepository.findAll();

        assertThat(transactions).hasSize(3);
        assertThat(payments).hasSize(2);
    }

    @Test
    void reseed_clearsExistingDataFirst() {
        // first reseed creates 3 + 2
        adminDataService.reseed();
        long firstTx = transactionRepository.count();
        long firstSp = scheduledPaymentRepository.count();

        // second reseed should clear and re-insert, not double up
        adminDataService.reseed();

        assertThat(transactionRepository.count()).isEqualTo(firstTx);
        assertThat(scheduledPaymentRepository.count()).isEqualTo(firstSp);
    }

    @Test
    void clearAfterReseed_emptiesEverything() {
        adminDataService.reseed();
        adminDataService.clear();

        assertThat(transactionRepository.count()).isZero();
        assertThat(scheduledPaymentRepository.count()).isZero();
    }
}
