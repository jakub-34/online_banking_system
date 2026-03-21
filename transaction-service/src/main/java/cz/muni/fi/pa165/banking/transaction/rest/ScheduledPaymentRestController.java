package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentBasicViewDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentCreateDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.data.model.ScheduledPayment;
import cz.muni.fi.pa165.banking.transaction.mappers.ScheduledPaymentMapper;
import cz.muni.fi.pa165.banking.transaction.service.ScheduledPaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/scheduled-payments")
public class ScheduledPaymentRestController {

    private final ScheduledPaymentService scheduledPaymentService;
    private final ScheduledPaymentMapper scheduledPaymentMapper;

    @Autowired
    public ScheduledPaymentRestController(ScheduledPaymentService scheduledPaymentService, ScheduledPaymentMapper scheduledPaymentMapper) {
        this.scheduledPaymentService = scheduledPaymentService;
        this.scheduledPaymentMapper = scheduledPaymentMapper;
    }

    @PostMapping
    public ResponseEntity<ScheduledPaymentDetailedViewDto> create(@Valid @RequestBody ScheduledPaymentCreateDto dto) {
        ScheduledPayment scheduledPayment = scheduledPaymentMapper.mapToEntity(dto);
        ScheduledPayment created = scheduledPaymentService.createScheduledPayment(scheduledPayment);
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduledPaymentMapper.mapToDetailedDto(created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ScheduledPaymentDetailedViewDto> getScheduledPayment(@PathVariable Long id) {
        ScheduledPayment scheduledPayment = scheduledPaymentService.findById(id);
        return ResponseEntity.ok(scheduledPaymentMapper.mapToDetailedDto(scheduledPayment));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<ScheduledPaymentBasicViewDto>> getScheduledPaymentsForAccount(@PathVariable Long accountId) {
        List<ScheduledPayment> scheduledPayments = scheduledPaymentService.findByAccountId(accountId);
        return ResponseEntity.ok(scheduledPaymentMapper.mapToBasicDtoList(scheduledPayments));
    }
}

