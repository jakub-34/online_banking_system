package cz.muni.fi.pa165.banking.account.rest;

import cz.muni.fi.pa165.banking.account.api.BalanceUpdateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountCreateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountDetailedViewDto;
import cz.muni.fi.pa165.banking.account.facade.BankAccountFacade;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/accounts")
public class BankAccountRestController {

    private final BankAccountFacade bankAccountFacade;

    @Autowired
    public BankAccountRestController(BankAccountFacade bankAccountFacade) {
        this.bankAccountFacade = bankAccountFacade;
    }

    @GetMapping(path = "/{id}")
    public ResponseEntity<BankAccountDetailedViewDto> findById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(bankAccountFacade.findById(id));
    }

    @GetMapping
    public List<BankAccountBasicViewDto> findByCustomerId(@RequestParam("customerId") Long customerId) {
        return bankAccountFacade.findByCustomerId(customerId);
    }

    @PostMapping
    public ResponseEntity<BankAccountDetailedViewDto> createAccount(
            @Valid @RequestBody BankAccountCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bankAccountFacade.createAccount(dto));
    }

    @PutMapping(path = "/{id}/freeze")
    public ResponseEntity<BankAccountDetailedViewDto> freezeAccount(@PathVariable("id") Long id) {
        return ResponseEntity.ok(bankAccountFacade.freezeAccount(id));
    }

    @PutMapping(path = "/{id}/unfreeze")
    public ResponseEntity<BankAccountDetailedViewDto> unfreezeAccount(@PathVariable("id") Long id) {
        return ResponseEntity.ok(bankAccountFacade.unfreezeAccount(id));
    }

    @PutMapping(path = "/{id}/close")
    public ResponseEntity<BankAccountDetailedViewDto> closeAccount(@PathVariable("id") Long id) {
        return ResponseEntity.ok(bankAccountFacade.closeAccount(id));
    }

    @PutMapping(path = "/{id}/credit")
    public ResponseEntity<BankAccountDetailedViewDto> creditAccount(
            @PathVariable("id") Long id, @Valid @RequestBody BalanceUpdateDto dto) {
        return ResponseEntity.ok(bankAccountFacade.creditAccount(id, dto.getAmount()));
    }

    @PutMapping(path = "/{id}/debit")
    public ResponseEntity<BankAccountDetailedViewDto> debitAccount(
            @PathVariable("id") Long id, @Valid @RequestBody BalanceUpdateDto dto) {
        return ResponseEntity.ok(bankAccountFacade.debitAccount(id, dto.getAmount()));
    }
}
