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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
    void getAllLogs_shouldReturnMappedBasicDtoPage() {
        Pageable pageable = PageRequest.of(0, 50);

        AuditLog log1 = TestDataFactory.auditLogEntity();
        AuditLog log2 = new AuditLog();
        log2.setId(2L);
        Page<AuditLog> logs = new PageImpl<>(List.of(log1, log2), pageable, 2);

        AuditLogBasicViewDto dto1 = TestDataFactory.auditLogBasicViewDto();
        AuditLogBasicViewDto dto2 = new AuditLogBasicViewDto();
        dto2.setId(2L);

        when(auditLogService.findAllLogs(pageable)).thenReturn(logs);
        when(auditLogMapper.mapToBasicDto(log1)).thenReturn(dto1);
        when(auditLogMapper.mapToBasicDto(log2)).thenReturn(dto2);

        Page<AuditLogBasicViewDto> result = auditLogFacade.getAllLogs(pageable);

        assertThat(result.getContent()).containsExactly(dto1, dto2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        verify(auditLogService).findAllLogs(pageable);
    }

    @Test
    void getAllLogs_shouldReturnEmptyPageWhenNoLogs() {
        Pageable pageable = PageRequest.of(0, 50);
        Page<AuditLog> logs = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(auditLogService.findAllLogs(pageable)).thenReturn(logs);

        Page<AuditLogBasicViewDto> result = auditLogFacade.getAllLogs(pageable);

        assertThat(result).isEmpty();
        verify(auditLogService).findAllLogs(pageable);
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
