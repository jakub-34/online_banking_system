package cz.muni.fi.pa165.banking.currency.mappers;

import cz.muni.fi.pa165.banking.currency.api.CurrencyCreateDto;
import cz.muni.fi.pa165.banking.currency.api.CurrencyDto;
import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CurrencyMapper {

    CurrencyDto mapToDto(Currency currency);

    @Mapping(target = "id", ignore = true)
    Currency mapToEntity(CurrencyCreateDto dto);

    List<CurrencyDto> mapToDtoList(List<Currency> currencies);
}
