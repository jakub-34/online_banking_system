package cz.muni.fi.pa165.banking.currency.facade;

import cz.muni.fi.pa165.banking.currency.api.CurrencyCreateDto;
import cz.muni.fi.pa165.banking.currency.api.CurrencyDto;
import cz.muni.fi.pa165.banking.currency.data.model.Currency;
import cz.muni.fi.pa165.banking.currency.integration.AuditClient;
import cz.muni.fi.pa165.banking.currency.mappers.CurrencyMapper;
import cz.muni.fi.pa165.banking.currency.service.CurrencyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CurrencyFacade {

    private final CurrencyService currencyService;
    private final CurrencyMapper currencyMapper;
    private final AuditClient auditClient;

    @Autowired
    public CurrencyFacade(CurrencyService currencyService,
                          CurrencyMapper currencyMapper,
                          AuditClient auditClient) {
        this.currencyService = currencyService;
        this.currencyMapper = currencyMapper;
        this.auditClient = auditClient;
    }

    @Transactional(readOnly = true)
    public CurrencyDto findById(Long id) {
        return currencyMapper.mapToDto(currencyService.findById(id));
    }

    @Transactional(readOnly = true)
    public CurrencyDto findByCode(String code) {
        return currencyMapper.mapToDto(currencyService.findByCode(code));
    }

    @Transactional(readOnly = true)
    public List<CurrencyDto> findAll() {
        return currencyMapper.mapToDtoList(currencyService.findAll());
    }

    @Transactional
    public CurrencyDto create(CurrencyCreateDto dto) {
        Currency currency = currencyMapper.mapToEntity(dto);
        Currency savedCurrency = currencyService.create(currency);
        auditClient.logAction(
                "CURRENCY",
                savedCurrency.getId(),
                "CURRENCY_CREATED",
                "currency-service",
                "code: " + savedCurrency.getCode() + ", name: " + savedCurrency.getName());
        return currencyMapper.mapToDto(savedCurrency);
    }

    @Transactional
    public void deleteById(Long id) {
        Currency currency = currencyService.findById(id);
        currencyService.deleteById(id);
        auditClient.logAction(
                "CURRENCY",
                currency.getId(),
                "CURRENCY_DELETED",
                "currency-service",
                "code: " + currency.getCode() + ", name: " + currency.getName());
    }
}
