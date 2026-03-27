package cz.muni.fi.pa165.banking.currency.facade;

import cz.muni.fi.pa165.banking.currency.api.ConvertRequestDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.mappers.ExchangeRateMapper;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ExchangeRateFacade {

    private final ExchangeRateService exchangeRateService;
    private final ExchangeRateMapper exchangeRateMapper;

    @Autowired
    public ExchangeRateFacade(ExchangeRateService exchangeRateService, ExchangeRateMapper exchangeRateMapper) {
        this.exchangeRateService = exchangeRateService;
        this.exchangeRateMapper = exchangeRateMapper;
    }

    public ExchangeRateDto findById(Long id) {
        return exchangeRateMapper.mapToDto(exchangeRateService.findById(id));
    }

    public ExchangeRateDto findByFromAndTo(String fromCurrencyCode, String toCurrencyCode) {
        return exchangeRateMapper.mapToDto(exchangeRateService.findByFromAndTo(fromCurrencyCode, toCurrencyCode));
    }

    public List<ExchangeRateDto> findAll() {
        return exchangeRateMapper.mapToDtoList(exchangeRateService.findAll());
    }

    public ExchangeRateDto save(ExchangeRateCreateDto dto) {
        ExchangeRate exchangeRate = exchangeRateMapper.mapToEntity(dto);
        return exchangeRateMapper.mapToDto(exchangeRateService.save(exchangeRate));
    }

    public BigDecimal convert(ConvertRequestDto dto) {
        return exchangeRateService.convert(dto.getFromCurrencyCode(), dto.getToCurrencyCode(), dto.getAmount());
    }

    public void deleteById(Long id) {
        exchangeRateService.deleteById(id);
    }
}
