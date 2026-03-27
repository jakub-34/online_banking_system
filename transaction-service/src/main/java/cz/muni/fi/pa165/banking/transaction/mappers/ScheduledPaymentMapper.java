package cz.muni.fi.pa165.banking.transaction.mappers;

import cz.muni.fi.pa165.banking.transaction.api.*;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ScheduledPaymentMapper {

    ScheduledPaymentBasicViewDto mapToBasicDto(ScheduledPayment scheduledPayment);

    ScheduledPaymentDetailedViewDto mapToDetailedDto(ScheduledPayment scheduledPayment);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    @Mapping(target = "lastExecutedAt", ignore = true)
    @Mapping(target = "failureCount", constant = "0")
    @Mapping(target = "nextExecutionDate", source = "startDate")
    ScheduledPayment mapToEntity(ScheduledPaymentCreateDto dto);

    List<ScheduledPaymentBasicViewDto> mapToBasicDtoList(List<ScheduledPayment> scheduledPayments);
}

