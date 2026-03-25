package cz.muni.fi.pa165.banking.account.facade;

import cz.muni.fi.pa165.banking.account.api.BankAccountBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountCreateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.integration.AuditClient;
import cz.muni.fi.pa165.banking.account.mappers.BankAccountMapper;
import cz.muni.fi.pa165.banking.account.service.BankAccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class BankAccountFacade {

    private final BankAccountService bankAccountService;
    private final BankAccountMapper bankAccountMapper;
    private final AuditClient auditClient;

    @Autowired
    public BankAccountFacade(BankAccountService bankAccountService,
                             BankAccountMapper bankAccountMapper,
                             AuditClient auditClient) {
        this.bankAccountService = bankAccountService;
        this.bankAccountMapper = bankAccountMapper;
        this.auditClient = auditClient;
    }

    public BankAccountDetailedViewDto findById(Long id) {
        return bankAccountMapper.mapToDetailedDto(bankAccountService.findById(id));
    }

    public List<BankAccountBasicViewDto> findByCustomerId(Long customerId) {
        return bankAccountMapper.mapToBasicDtoList(bankAccountService.findByCustomerId(customerId));
    }

    public BankAccountDetailedViewDto createAccount(BankAccountCreateDto dto) {
        BankAccount bankAccount = bankAccountMapper.mapToEntity(dto);
        BankAccount saved = bankAccountService.createAccount(bankAccount);
        auditClient.logAction("ACCOUNT", saved.getId(), "ACCOUNT_CREATED", "account-service", null);
        return bankAccountMapper.mapToDetailedDto(saved);
    }

    /**
     * Non-trivial business logic: Account freeze with validation.
     * Only ACTIVE accounts can be frozen.
     */
    public BankAccountDetailedViewDto freezeAccount(Long id) {
        BankAccount account = bankAccountService.freezeAccount(id);
        auditClient.logAction("ACCOUNT", id, "ACCOUNT_FROZEN", "account-service", null);
        return bankAccountMapper.mapToDetailedDto(account);
    }

    public BankAccountDetailedViewDto unfreezeAccount(Long id) {
        BankAccount account = bankAccountService.unfreezeAccount(id);
        auditClient.logAction("ACCOUNT", id, "ACCOUNT_UNFROZEN", "account-service", null);
        return bankAccountMapper.mapToDetailedDto(account);
    }

    public BankAccountDetailedViewDto closeAccount(Long id) {
        BankAccount account = bankAccountService.closeAccount(id);
        auditClient.logAction("ACCOUNT", id, "ACCOUNT_CLOSED", "account-service", null);
        return bankAccountMapper.mapToDetailedDto(account);
    }

    public BankAccountDetailedViewDto creditAccount(Long id, BigDecimal amount) {
        BankAccount account = bankAccountService.creditAccount(id, amount);
        auditClient.logAction("ACCOUNT", id, "ACCOUNT_CREDITED", "account-service", "amount: " + amount);
        return bankAccountMapper.mapToDetailedDto(account);
    }

    public BankAccountDetailedViewDto debitAccount(Long id, BigDecimal amount) {
        BankAccount account = bankAccountService.debitAccount(id, amount);
        auditClient.logAction("ACCOUNT", id, "ACCOUNT_DEBITED", "account-service", "amount: " + amount);
        return bankAccountMapper.mapToDetailedDto(account);
    }
}
