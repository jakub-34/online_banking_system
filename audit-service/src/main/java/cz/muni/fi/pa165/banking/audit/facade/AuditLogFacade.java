package cz.muni.fi.pa165.banking.audit.facade;

import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import cz.muni.fi.pa165.banking.audit.mappers.AuditLogMapper;
import cz.muni.fi.pa165.banking.audit.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Service
public class AuditLogFacade {

	private final AuditLogService auditLogService;
    private final AuditLogMapper auditLogMapper;

    public AuditLogFacade(AuditLogService auditLogService, AuditLogMapper auditLogMapper) {
        this.auditLogService = auditLogService;
        this.auditLogMapper = auditLogMapper;
    }

    public AuditLogDetailedViewDto createAuditLog(AuditLogCreateDto dto) {
        AuditLog auditLog = auditLogMapper.mapToEntity(dto);
        AuditLog savedLog = auditLogService.saveLog(auditLog);
        return auditLogMapper.mapToDetailedDto(savedLog);
    }

    public Page<AuditLogBasicViewDto> getAllLogs(Pageable pageable) {
        return auditLogService.findAllLogs(pageable)
                .map(auditLogMapper::mapToBasicDto);
    }

    public AuditLogDetailedViewDto getLogById(Long id) {
        AuditLog log = auditLogService.findLogById(id);
        return auditLogMapper.mapToDetailedDto(log);
    }

    public List<AuditLogBasicViewDto> getLogsByEntity(Long entityId, String entityType) {
        List<AuditLog> logs = auditLogService.findLogsByEntity(entityId, entityType);
        return auditLogMapper.mapToBasicDtoList(logs);
    }
	
}
