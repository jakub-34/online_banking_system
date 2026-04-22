package cz.muni.fi.pa165.banking.currency.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditClientTest {

    @Mock
    private JmsTemplate jmsTemplate;

    @Test
    void logAction_serializesPayloadAndSendsToConfiguredQueue() {
        AuditClient auditClient = new AuditClient(jmsTemplate, new ObjectMapper(), "audit.logs.queue");

        auditClient.logAction(
                "CURRENCY",
                7L,
                "EXCHANGE_RATE_CREATED",
                "currency-service",
                "pair: CZK -> EUR, rate: 0.04");

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(jmsTemplate).convertAndSend(eq("audit.logs.queue"), payloadCaptor.capture());

        String payload = payloadCaptor.getValue();
        assertThat(payload).contains("\"entity_type\":\"CURRENCY\"");
        assertThat(payload).contains("\"entity_id\":7");
        assertThat(payload).contains("\"action\":\"EXCHANGE_RATE_CREATED\"");
        assertThat(payload).contains("\"performed_by\":\"currency-service\"");
        assertThat(payload).contains("\"details\":\"pair: CZK -> EUR, rate: 0.04\"");
    }
}
