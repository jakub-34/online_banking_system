package cz.muni.fi.pa165.banking.currency.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditClientTest {

    @Mock
    private JmsTemplate jmsTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @Test
    void logAction_serializesPayloadAndSendsToConfiguredQueue() throws Exception {
        AuditClient auditClient = new AuditClient(jmsTemplate, objectMapper, "audit.logs.queue");
        when(objectMapper.writeValueAsString(org.mockito.ArgumentMatchers.any())).thenReturn("""
                {"entity_type":"CURRENCY","entity_id":7,"action":"EXCHANGE_RATE_CREATED","performed_by":"currency-service","details":"pair: CZK -> EUR, rate: 0.04"}
                """.trim());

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

    @Test
    void logAction_whenSerializationFails_propagatesExceptionAndDoesNotSendMessage() throws Exception {
        AuditClient auditClient = new AuditClient(jmsTemplate, objectMapper, "audit.logs.queue");
        when(objectMapper.writeValueAsString(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new RuntimeException("serialization failed"));

        assertThatThrownBy(() -> auditClient.logAction(
                "CURRENCY",
                7L,
                "EXCHANGE_RATE_CREATED",
                "currency-service",
                "pair: CZK -> EUR, rate: 0.04"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("serialization failed");

        verify(jmsTemplate, never()).convertAndSend(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void logAction_whenJmsSendFails_propagatesException() throws Exception {
        AuditClient auditClient = new AuditClient(jmsTemplate, objectMapper, "audit.logs.queue");
        when(objectMapper.writeValueAsString(org.mockito.ArgumentMatchers.any())).thenReturn("{\"ok\":true}");
        doThrow(new RuntimeException("broker unavailable"))
                .when(jmsTemplate)
                .convertAndSend("audit.logs.queue", "{\"ok\":true}");

        assertThatThrownBy(() -> auditClient.logAction(
                "CURRENCY",
                7L,
                "EXCHANGE_RATE_CREATED",
                "currency-service",
                "pair: CZK -> EUR, rate: 0.04"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("broker unavailable");
    }
}
