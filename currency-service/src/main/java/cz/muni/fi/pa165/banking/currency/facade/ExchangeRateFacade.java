package cz.muni.fi.pa165.banking.currency.facade;

import cz.muni.fi.pa165.banking.currency.api.ConvertRequestDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.data.model.ExchangeRate;
import cz.muni.fi.pa165.banking.currency.integration.AuditClient;
import cz.muni.fi.pa165.banking.currency.mappers.ExchangeRateMapper;
import cz.muni.fi.pa165.banking.currency.service.ExchangeRateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ExchangeRateFacade {

    private final ExchangeRateService exchangeRateService;
    private final ExchangeRateMapper exchangeRateMapper;
    private final AuditClient auditClient;

    @Autowired
    public ExchangeRateFacade(ExchangeRateService exchangeRateService,
                              ExchangeRateMapper exchangeRateMapper,
                              AuditClient auditClient) {
        this.exchangeRateService = exchangeRateService;
        this.exchangeRateMapper = exchangeRateMapper;
        this.auditClient = auditClient;
    }

    @Transactional(readOnly = true)
    public ExchangeRateDto findById(Long id) {
        return exchangeRateMapper.mapToDto(exchangeRateService.findById(id));
    }

    @Transactional(readOnly = true)
    public ExchangeRateDto findByFromAndTo(String fromCurrencyCode, String toCurrencyCode) {
        return exchangeRateMapper.mapToDto(exchangeRateService.findByFromAndTo(fromCurrencyCode, toCurrencyCode));
    }

    @Transactional(readOnly = true)
    public List<ExchangeRateDto> findAll() {
        return exchangeRateMapper.mapToDtoList(exchangeRateService.findAll());
    }

    @Transactional
    public ExchangeRateDto save(ExchangeRateCreateDto dto) {
        ExchangeRate exchangeRate = exchangeRateMapper.mapToEntity(dto);
        ExchangeRate savedExchangeRate = exchangeRateService.save(exchangeRate);
        auditClient.logAction(
                "CURRENCY",
                savedExchangeRate.getId(),
                "EXCHANGE_RATE_CREATED",
                "currency-service",
                "pair: " + savedExchangeRate.getFromCurrencyCode() + " -> "
                        + savedExchangeRate.getToCurrencyCode() + ", rate: " + savedExchangeRate.getRate());
        return exchangeRateMapper.mapToDto(savedExchangeRate);
    }

    @Transactional(readOnly = true)
    public BigDecimal convert(ConvertRequestDto dto) {
        return exchangeRateService.convert(dto.getFromCurrencyCode(), dto.getToCurrencyCode(), dto.getAmount());
    }

    @Transactional
    public void deleteById(Long id) {
        ExchangeRate exchangeRate = exchangeRateService.findById(id);
        exchangeRateService.deleteById(id);
        auditClient.logAction(
                "CURRENCY",
                exchangeRate.getId(),
                "EXCHANGE_RATE_DELETED",
                "currency-service",
                "pair: " + exchangeRate.getFromCurrencyCode() + " -> "
                        + exchangeRate.getToCurrencyCode() + ", rate: " + exchangeRate.getRate());
    }
}
