package cz.muni.fi.pa165.banking.audit.facade;

import cz.muni.fi.pa165.banking.audit.data.enums.EntityType;
import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.audit.mappers.AuditLogMapper;
import cz.muni.fi.pa165.banking.audit.service.AuditLogService;
import cz.muni.fi.pa165.banking.audit.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogFacadeTest {

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private AuditLogMapper auditLogMapper;

    @InjectMocks
    private AuditLogFacade auditLogFacade;

    @Test
    void createAuditLog_shouldMapDtoToEntitySaveAndReturnDetailedDto() {
        AuditLogCreateDto createDto = new AuditLogCreateDto();
        createDto.setEntityType("ACCOUNT");
        createDto.setEntityId(1L);
        createDto.setAction("CREATE");
        createDto.setPerformedBy("user1");

        AuditLog entity = new AuditLog();
        entity.setEntityType(EntityType.ACCOUNT);
        entity.setEntityId(1L);

        AuditLog savedEntity = new AuditLog();
        savedEntity.setId(10L);
        savedEntity.setEntityType(EntityType.ACCOUNT);
        savedEntity.setEntityId(1L);

        AuditLogDetailedViewDto detailedDto = new AuditLogDetailedViewDto();
        detailedDto.setId(10L);
        detailedDto.setEntityType("ACCOUNT");
        detailedDto.setEntityId(1L);
        detailedDto.setAction("CREATE");

        when(auditLogMapper.mapToEntity(createDto)).thenReturn(entity);
        when(auditLogService.saveLog(entity)).thenReturn(savedEntity);
        when(auditLogMapper.mapToDetailedDto(savedEntity)).thenReturn(detailedDto);

        AuditLogDetailedViewDto result = auditLogFacade.createAuditLog(createDto);

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getEntityType()).isEqualTo("ACCOUNT");
        assertThat(result.getAction()).isEqualTo("CREATE");

        var inOrder = inOrder(auditLogMapper, auditLogService);
        inOrder.verify(auditLogMapper).mapToEntity(createDto);
        inOrder.verify(auditLogService).saveLog(entity);
        inOrder.verify(auditLogMapper).mapToDetailedDto(savedEntity);
    }

    @Test
    void getAllLogs_shouldReturnMappedBasicDtoList() {
        AuditLog log1 = TestDataFactory.auditLogEntity();
        AuditLog log2 = new AuditLog();
        log2.setId(2L);
        List<AuditLog> logs = List.of(log1, log2);

        AuditLogBasicViewDto dto1 = TestDataFactory.auditLogBasicViewDto();
        AuditLogBasicViewDto dto2 = new AuditLogBasicViewDto();
        dto2.setId(2L);
        List<AuditLogBasicViewDto> dtos = List.of(dto1, dto2);

        when(auditLogService.findAllLogs()).thenReturn(logs);
        when(auditLogMapper.mapToBasicDtoList(logs)).thenReturn(dtos);

        List<AuditLogBasicViewDto> result = auditLogFacade.getAllLogs();

        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(dto1, dto2);
        verify(auditLogService).findAllLogs();
        verify(auditLogMapper).mapToBasicDtoList(logs);
    }

    @Test
    void getAllLogs_shouldReturnEmptyListWhenNoLogs() {
        when(auditLogService.findAllLogs()).thenReturn(Collections.emptyList());
        when(auditLogMapper.mapToBasicDtoList(Collections.emptyList())).thenReturn(Collections.emptyList());

        List<AuditLogBasicViewDto> result = auditLogFacade.getAllLogs();

        assertThat(result).isEmpty();
        verify(auditLogService).findAllLogs();
    }

    @Test
    void getLogById_shouldReturnDetailedDto() {
        AuditLog log = new AuditLog();
        log.setId(7L);
        log.setEntityType(EntityType.TRANSACTION);
        log.setPerformedBy("system");

        AuditLogDetailedViewDto detailedDto = new AuditLogDetailedViewDto();
        detailedDto.setId(7L);
        detailedDto.setEntityType("TRANSACTION");
        detailedDto.setPerformedBy("system");

        when(auditLogService.findLogById(7L)).thenReturn(log);
        when(auditLogMapper.mapToDetailedDto(log)).thenReturn(detailedDto);

        AuditLogDetailedViewDto result = auditLogFacade.getLogById(7L);

        assertThat(result.getId()).isEqualTo(7L);
        assertThat(result.getEntityType()).isEqualTo("TRANSACTION");
        assertThat(result.getPerformedBy()).isEqualTo("system");
        verify(auditLogService).findLogById(7L);
        verify(auditLogMapper).mapToDetailedDto(log);
    }

    @Test
    void getLogById_shouldPropagateExceptionWhenNotFound() {
        when(auditLogService.findLogById(99L))
                .thenThrow(new ResourceNotFoundException("Audit log with ID 99 not found"));

        assertThatThrownBy(() -> auditLogFacade.getLogById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(auditLogMapper, never()).mapToDetailedDto(any());
    }

    @Test
    void getLogsByEntity_shouldReturnMappedBasicDtoList() {
        AuditLog log1 = TestDataFactory.auditLogEntity();
        List<AuditLog> logs = List.of(log1);

        AuditLogBasicViewDto dto1 = TestDataFactory.auditLogBasicViewDto();
        List<AuditLogBasicViewDto> dtos = List.of(dto1);

        when(auditLogService.findLogsByEntity(TestDataFactory.ENTITY_ID, TestDataFactory.ENTITY_TYPE_ACCOUNT)).thenReturn(logs);
        when(auditLogMapper.mapToBasicDtoList(logs)).thenReturn(dtos);

        List<AuditLogBasicViewDto> result = auditLogFacade.getLogsByEntity(TestDataFactory.ENTITY_ID, TestDataFactory.ENTITY_TYPE_ACCOUNT);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEntityId()).isEqualTo(TestDataFactory.ENTITY_ID);
        assertThat(result.get(0).getEntityType()).isEqualTo(TestDataFactory.ENTITY_TYPE_ACCOUNT);
        verify(auditLogService).findLogsByEntity(TestDataFactory.ENTITY_ID, TestDataFactory.ENTITY_TYPE_ACCOUNT);
        verify(auditLogMapper).mapToBasicDtoList(logs);
    }
}
