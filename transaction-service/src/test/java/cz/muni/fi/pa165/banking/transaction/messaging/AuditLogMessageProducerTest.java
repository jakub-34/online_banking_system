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
    void sendAuditLog_serializationError_throwsIllegalStateException() throws Exception {
        AuditLogDto dto = new AuditLogDto();
        doThrow(new RuntimeException("boom")).when(objectMapper).writeValueAsString(any(AuditLogDto.class));

        assertThrows(IllegalStateException.class, () -> producer.sendAuditLog(dto));
    }
}



