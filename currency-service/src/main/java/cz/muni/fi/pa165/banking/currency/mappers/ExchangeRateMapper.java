package cz.muni.fi.pa165.banking.currency.mappers;

import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ExchangeRateMapper {

    @Mapping(source = "fromCurrency.code", target = "fromCurrencyCode")
    @Mapping(source = "toCurrency.code", target = "toCurrencyCode")
    ExchangeRateDto mapToDto(ExchangeRate exchangeRate);

    @Mapping(source = "fromCurrency.code", target = "fromCurrencyCode")
    @Mapping(source = "toCurrency.code", target = "toCurrencyCode")
    List<ExchangeRateDto> mapToDtoList(List<ExchangeRate> exchangeRates);
}
