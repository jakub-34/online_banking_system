package cz.muni.fi.pa165.banking.transaction.rest;

import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentBasicViewDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentCreateDto;
import cz.muni.fi.pa165.banking.transaction.api.ScheduledPaymentDetailedViewDto;
import cz.muni.fi.pa165.banking.transaction.facade.ScheduledPaymentFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/scheduled-payments")
@Tag(name = "Scheduled Payments", description = "Operations related to recurring scheduled payments")
public class ScheduledPaymentRestController {

    private final ScheduledPaymentFacade scheduledPaymentFacade;

    @Autowired
    public ScheduledPaymentRestController(ScheduledPaymentFacade scheduledPaymentFacade) {
        this.scheduledPaymentFacade = scheduledPaymentFacade;
    }

    @Operation(summary = "Create a scheduled payment", description = "Creates a new scheduled payment with defined recurrence.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Scheduled payment created successfully",
                    content = @Content(schema = @Schema(implementation = ScheduledPaymentDetailedViewDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input or validation error")
    })
    @PostMapping
    public ResponseEntity<ScheduledPaymentDetailedViewDto> create(@Valid @RequestBody ScheduledPaymentCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduledPaymentFacade.create(dto));
    }

    @Operation(summary = "Get scheduled payment by ID", description = "Retrieves details of a specific scheduled payment.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Scheduled payment found",
                    content = @Content(schema = @Schema(implementation = ScheduledPaymentDetailedViewDto.class))),
            @ApiResponse(responseCode = "404", description = "Scheduled payment not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ScheduledPaymentDetailedViewDto> getScheduledPayment(@PathVariable Long id) {
        return ResponseEntity.ok(scheduledPaymentFacade.findById(id));
    }

    @Operation(summary = "Get scheduled payments for account", description = "Retrieves all scheduled payments for a specific source account.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of scheduled payments found")
    })
    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<ScheduledPaymentBasicViewDto>> getScheduledPaymentsForAccount(@PathVariable Long accountId) {
        return ResponseEntity.ok(scheduledPaymentFacade.findByAccountId(accountId));
    }
}
