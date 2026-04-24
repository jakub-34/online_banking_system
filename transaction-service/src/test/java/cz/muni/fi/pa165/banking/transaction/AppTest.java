package cz.muni.fi.pa165.banking.transaction;

import cz.muni.fi.pa165.banking.transaction.integration.AccountClient;
import cz.muni.fi.pa165.banking.transaction.integration.CurrencyClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import cz.muni.fi.pa165.banking.transaction.messaging.AuditLogMessageProducer;

@SpringBootTest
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

