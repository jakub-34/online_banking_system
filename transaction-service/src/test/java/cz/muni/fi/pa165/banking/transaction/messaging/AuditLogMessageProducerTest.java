package cz.muni.fi.pa165.banking.transaction.messaging;

import cz.muni.fi.pa165.banking.transaction.integration.dto.AuditLogDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogMessageProducerTest {

    @Mock
    private JmsTemplate jmsTemplate;

    @Mock
    private ObjectMapper objectMapper;

    private AuditLogMessageProducer producer;

    @BeforeEach
    void setUp() {
        producer = new AuditLogMessageProducer(jmsTemplate, objectMapper, "audit.logs.queue");
    }

    @Test
    void sendAuditLog_serializesAndSendsMessage() throws Exception {
        AuditLogDto dto = new AuditLogDto();
        dto.setAction("DEPOSIT");

        when(objectMapper.writeValueAsString(dto)).thenReturn("{\"action\":\"DEPOSIT\"}");

        producer.sendAuditLog(dto);

        verify(jmsTemplate).convertAndSend("audit.logs.queue", "{\"action\":\"DEPOSIT\"}");
    }

    @Test
    void sendAuditLog_serializationFails_swallowsExceptionAndDoesNotSend() throws Exception {
        AuditLogDto dto = new AuditLogDto();
        when(objectMapper.writeValueAsString(dto)).thenThrow(new RuntimeException("boom"));

        producer.sendAuditLog(dto);

        verify(jmsTemplate, org.mockito.Mockito.never()).convertAndSend(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void sendAuditLog_jmsThrows_swallowsException() throws Exception {
        AuditLogDto dto = new AuditLogDto();
        dto.setAction("WITHDRAW");
        when(objectMapper.writeValueAsString(dto)).thenReturn("{\"action\":\"WITHDRAW\"}");
        doThrow(new RuntimeException("broker unreachable"))
                .when(jmsTemplate).convertAndSend(any(String.class), any(String.class));

        // Audit failures must never break the calling business operation.
        producer.sendAuditLog(dto);

        verify(jmsTemplate).convertAndSend("audit.logs.queue", "{\"action\":\"WITHDRAW\"}");
    }

    @Test
    void sendAuditLog_usesConfiguredQueueName() throws Exception {
        AuditLogMessageProducer alt = new AuditLogMessageProducer(jmsTemplate, objectMapper, "alt.audit.queue");
        AuditLogDto dto = new AuditLogDto();
        dto.setAction("TRANSFER");
        when(objectMapper.writeValueAsString(dto)).thenReturn("{\"action\":\"TRANSFER\"}");

        alt.sendAuditLog(dto);

        verify(jmsTemplate).convertAndSend("alt.audit.queue", "{\"action\":\"TRANSFER\"}");
    }
}



