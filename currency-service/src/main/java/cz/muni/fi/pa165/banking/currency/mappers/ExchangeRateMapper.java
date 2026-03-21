package cz.muni.fi.pa165.banking.currency.mappers;

import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ExchangeRateMapper {

    ExchangeRateDto mapToDto(ExchangeRate exchangeRate);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "fetchedAt", ignore = true)
    ExchangeRate mapToEntity(ExchangeRateCreateDto dto);

    List<ExchangeRateDto> mapToDtoList(List<ExchangeRate> exchangeRates);
}
