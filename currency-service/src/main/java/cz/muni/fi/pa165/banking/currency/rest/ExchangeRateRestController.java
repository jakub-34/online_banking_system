package cz.muni.fi.pa165.banking.currency.rest;

import cz.muni.fi.pa165.banking.currency.api.ConvertRequestDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateCreateDto;
import cz.muni.fi.pa165.banking.currency.api.ExchangeRateDto;
import cz.muni.fi.pa165.banking.currency.facade.ExchangeRateFacade;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping(path = "/exchange-rates")
public class ExchangeRateRestController {

    private final ExchangeRateFacade exchangeRateFacade;

    @Autowired
    public ExchangeRateRestController(ExchangeRateFacade exchangeRateFacade) {
        this.exchangeRateFacade = exchangeRateFacade;
    }

    @GetMapping(path = "/{id}")
    public ResponseEntity<ExchangeRateDto> findById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(exchangeRateFacade.findById(id));
    }

    @GetMapping(params = {"from", "to"})
    public ResponseEntity<ExchangeRateDto> findByFromAndTo(
            @RequestParam("from") String fromCurrencyCode,
            @RequestParam("to") String toCurrencyCode) {
        return ResponseEntity.ok(exchangeRateFacade.findByFromAndTo(fromCurrencyCode, toCurrencyCode));
    }

    @GetMapping
    public List<ExchangeRateDto> findAll() {
        return exchangeRateFacade.findAll();
    }

    @PostMapping
    public ResponseEntity<ExchangeRateDto> save(@Valid @RequestBody ExchangeRateCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exchangeRateFacade.save(dto));
    }

    @PostMapping(path = "/convert")
    public ResponseEntity<BigDecimal> convert(@Valid @RequestBody ConvertRequestDto dto) {
        return ResponseEntity.ok(exchangeRateFacade.convert(dto));
    }

    @DeleteMapping(path = "/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable("id") Long id) {
        exchangeRateFacade.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
