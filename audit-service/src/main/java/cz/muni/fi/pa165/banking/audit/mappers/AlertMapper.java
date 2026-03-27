package cz.muni.fi.pa165.banking.audit.mappers;

import cz.muni.fi.pa165.banking.audit.api.AlertBasicViewDto;
import cz.muni.fi.pa165.banking.audit.api.AlertDetailedViewDto;
import cz.muni.fi.pa165.banking.audit.data.model.Alert;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AlertMapper {

    AlertBasicViewDto mapToBasicDto(Alert alert);

    AlertDetailedViewDto mapToDetailedDto(Alert alert);

    List<AlertBasicViewDto> mapToBasicDtoList(List<Alert> alerts);
}