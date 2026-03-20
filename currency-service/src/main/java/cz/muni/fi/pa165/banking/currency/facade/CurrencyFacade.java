package cz.muni.fi.pa165.banking.currency.facade;

import cz.muni.fi.pa165.banking.currency.api.CurrencyCreateDto;
import cz.muni.fi.pa165.banking.currency.api.CurrencyDto;
import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.mappers.CurrencyMapper;
import cz.muni.fi.pa165.banking.currency.service.CurrencyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CurrencyFacade {

    private final CurrencyService currencyService;
    private final CurrencyMapper currencyMapper;

    @Autowired
    public CurrencyFacade(CurrencyService currencyService, CurrencyMapper currencyMapper) {
        this.currencyService = currencyService;
        this.currencyMapper = currencyMapper;
    }

    public CurrencyDto findById(Long id) {
        return currencyMapper.mapToDto(currencyService.findById(id));
    }

    public CurrencyDto findByCode(String code) {
        return currencyMapper.mapToDto(currencyService.findByCode(code));
    }

    public List<CurrencyDto> findAll() {
        return currencyMapper.mapToDtoList(currencyService.findAll());
    }

    public CurrencyDto create(CurrencyCreateDto dto) {
        Currency currency = currencyMapper.mapToEntity(dto);
        return currencyMapper.mapToDto(currencyService.create(currency));
    }

    public void deleteById(Long id) {
        currencyService.deleteById(id);
    }
}
