package cz.muni.fi.pa165.banking.account.rest;

import cz.muni.fi.pa165.banking.account.api.CustomerBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.CustomerCreateDto;
import cz.muni.fi.pa165.banking.account.api.CustomerDetailedViewDto;
import cz.muni.fi.pa165.banking.account.facade.CustomerFacade;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/customers")
public class CustomerRestController {

    private final CustomerFacade customerFacade;

    @Autowired
    public CustomerRestController(CustomerFacade customerFacade) {
        this.customerFacade = customerFacade;
    }

    @GetMapping
    public List<CustomerBasicViewDto> findAll() {
        return customerFacade.findAll();
    }

    @GetMapping(path = "/{id}")
    public ResponseEntity<CustomerDetailedViewDto> findById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(customerFacade.findById(id));
    }

    @PostMapping
    public ResponseEntity<CustomerDetailedViewDto> createCustomer(
            @Valid @RequestBody CustomerCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerFacade.createCustomer(dto));
    }

    @PutMapping(path = "/{id}")
    public ResponseEntity<CustomerDetailedViewDto> updateCustomer(
            @PathVariable("id") Long id,
            @Valid @RequestBody CustomerCreateDto dto) {
        return ResponseEntity.ok(customerFacade.updateCustomer(id, dto));
    }

    @DeleteMapping(path = "/{id}")
    public ResponseEntity<Void> deleteCustomer(@PathVariable("id") Long id) {
        customerFacade.deleteCustomer(id);
        return ResponseEntity.noContent().build();
    }
}
