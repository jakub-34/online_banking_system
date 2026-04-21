package cz.muni.fi.pa165.banking.account.integration;

import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.exceptions.InsufficientFundsException;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.integration.dto.AccountOperationRequest;
import cz.muni.fi.pa165.banking.account.integration.dto.AccountOperationResponse;
import cz.muni.fi.pa165.banking.account.integration.dto.AccountOperationType;
import cz.muni.fi.pa165.banking.account.service.BankAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class AccountOperationsListener {

    private static final Logger log = LoggerFactory.getLogger(AccountOperationsListener.class);

    private final BankAccountService bankAccountService;
    private final ObjectMapper objectMapper;

    public AccountOperationsListener(BankAccountService bankAccountService, ObjectMapper objectMapper) {
        this.bankAccountService = bankAccountService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @JmsListener(destination = "${account.operations.queue.name}")
    public String handleAccountOperation(String messageJson) {
        log.info("Received account operation request: {}", messageJson);
        try {
            AccountOperationRequest request = objectMapper.readValue(messageJson, AccountOperationRequest.class);
            AccountOperationType operationType = AccountOperationType.valueOf(request.getOperation());
            BankAccount account = processOperation(operationType, request);
            return objectMapper.writeValueAsString(AccountOperationResponse.success(account));
        } catch (ResourceNotFoundException e) {
            log.warn("Account not found: {}", e.getMessage());
            return serializeErrorResponse(e.getMessage());
        } catch (InsufficientFundsException e) {
            log.warn("Insufficient funds: {}", e.getMessage());
            return serializeErrorResponse(e.getMessage());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid operation or account state: {}", e.getMessage());
            return serializeErrorResponse(e.getMessage());
        } catch (Exception e) {
            log.error("Failed to process account operation: {}", e.getMessage(), e);
            return serializeErrorResponse("Internal error processing account operation");
        }
    }

    private BankAccount processOperation(AccountOperationType operationType, AccountOperationRequest request) {
        return switch (operationType) {
            case GET_ACCOUNT -> bankAccountService.findById(request.getAccountId());
            case CREDIT -> bankAccountService.creditAccount(request.getAccountId(), request.getAmount());
            case DEBIT -> bankAccountService.debitAccount(request.getAccountId(), request.getAmount());
        };
    }

    private String serializeErrorResponse(String message) {
        try {
            return objectMapper.writeValueAsString(AccountOperationResponse.error(message));
        } catch (Exception e) {
            log.error("Failed to serialize error response: {}", e.getMessage(), e);
            return "{\"success\":false,\"error_message\":\"Internal serialization error\"}";
        }
    }
}
