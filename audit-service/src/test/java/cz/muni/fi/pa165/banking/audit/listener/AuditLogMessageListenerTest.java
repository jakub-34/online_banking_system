package cz.muni.fi.pa165.banking.audit.listener;

import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.listeners.AuditLogMessageListener;
import cz.muni.fi.pa165.banking.audit.mappers.AuditLogMapper;
import cz.muni.fi.pa165.banking.audit.service.AuditLogService;
import cz.muni.fi.pa165.banking.audit.metrics.AuditMetricsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogMessageListenerTest {

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private AuditLogMapper auditLogMapper;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private AuditMetricsService auditMetricsService;

    @InjectMocks
    private AuditLogMessageListener listener;

    @Test
    void onMessage_validJson_shouldDeserializeMapAndSave() throws Exception {
        String jsonPayload = "{\"entity_type\":\"ACCOUNT\",\"action\":\"CREATE\"}";
        
        AuditLogCreateDto mockDto = new AuditLogCreateDto();
        AuditLog mockEntity = new AuditLog();

        when(objectMapper.readValue(jsonPayload, AuditLogCreateDto.class)).thenReturn(mockDto);
        when(auditLogMapper.mapToEntity(mockDto)).thenReturn(mockEntity);

        listener.onMessage(jsonPayload);

        verify(objectMapper, times(1)).readValue(jsonPayload, AuditLogCreateDto.class);
        verify(auditLogMapper, times(1)).mapToEntity(mockDto);
        verify(auditLogService, times(1)).saveLog(mockEntity);
        verify(auditMetricsService, times(1)).auditMessageProcessed();
        verify(auditMetricsService, never()).auditMessageFailed();
    }

    @Test
    void onMessage_invalidJson_shouldThrowRuntimeExceptionForRollback() throws Exception {
        String badJsonPayload = "invalid-json";

        when(objectMapper.readValue(badJsonPayload, AuditLogCreateDto.class))
                .thenThrow(new RuntimeException("JSON parse error"));

        assertThatThrownBy(() -> listener.onMessage(badJsonPayload))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Error processing JMS message");

        verifyNoInteractions(auditLogMapper);
        verifyNoInteractions(auditLogService);
        verify(auditMetricsService, times(1)).auditMessageFailed();
        verify(auditMetricsService, never()).auditMessageProcessed();
    }
}