package cz.muni.fi.pa165.banking.transaction;

import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;
import cz.muni.fi.pa165.banking.transaction.util.TestSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AppTest {

    @MockitoBean
    private AuditLogMessageProducer auditLogMessageProducer;

    @MockitoBean
    private AccountClient accountClient;

    @MockitoBean
    private CurrencyClient currencyClient;

    @Test
    void contextLoads() {
    }
}
