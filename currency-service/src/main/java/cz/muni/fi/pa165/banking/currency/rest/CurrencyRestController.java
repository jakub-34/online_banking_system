package cz.muni.fi.pa165.banking.currency.rest;

import cz.muni.fi.pa165.banking.currency.api.CurrencyCreateDto;
import cz.muni.fi.pa165.banking.currency.api.CurrencyDto;
import cz.muni.fi.pa165.banking.currency.facade.CurrencyFacade;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/currencies")
public class CurrencyRestController {

    private final CurrencyFacade currencyFacade;

    @Autowired
    public CurrencyRestController(CurrencyFacade currencyFacade) {
        this.currencyFacade = currencyFacade;
    }

    @GetMapping(path = "/{id}")
    public ResponseEntity<CurrencyDto> findById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(currencyFacade.findById(id));
    }

    @GetMapping(path = "/code/{code}")
    public ResponseEntity<CurrencyDto> findByCode(@PathVariable("code") String code) {
        return ResponseEntity.ok(currencyFacade.findByCode(code));
    }

    @GetMapping
    public List<CurrencyDto> findAll() {
        return currencyFacade.findAll();
    }

    @PostMapping
    public ResponseEntity<CurrencyDto> create(@Valid @RequestBody CurrencyCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(currencyFacade.create(dto));
    }

    @DeleteMapping(path = "/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable("id") Long id) {
        currencyFacade.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
