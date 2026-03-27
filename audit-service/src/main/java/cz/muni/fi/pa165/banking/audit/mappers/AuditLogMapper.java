package cz.muni.fi.pa165.banking.audit.mappers;

import cz.muni.fi.pa165.banking.audit.api.AuditLogBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogCreateDto;
import cz.muni.fi.pa165.banking.audit.api.AuditLogDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.model.AuditLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AuditLogMapper {

    AuditLogBasicViewDto mapToBasicDto(AuditLog auditLog);

    AuditLogDetailedViewDto mapToDetailedDto(AuditLog auditLog);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "timestamp", expression = "java(java.time.LocalDateTime.now())")
    AuditLog mapToEntity(AuditLogCreateDto dto);

    List<AuditLogBasicViewDto> mapToBasicDtoList(List<AuditLog> auditLogs);
}