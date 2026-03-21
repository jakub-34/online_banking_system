package cz.muni.fi.pa165.banking.account.facade;

import cz.muni.fi.pa165.banking.account.api.BankAccountBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountCreateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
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

    @Autowired
    public BankAccountFacade(BankAccountService bankAccountService,
                             BankAccountMapper bankAccountMapper) {
        this.bankAccountService = bankAccountService;
        this.bankAccountMapper = bankAccountMapper;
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
        return bankAccountMapper.mapToDetailedDto(saved);
    }

    /**
     * Non-trivial business logic: Account freeze with validation.
     * Only ACTIVE accounts can be frozen.
     */
    public BankAccountDetailedViewDto freezeAccount(Long id) {
        return bankAccountMapper.mapToDetailedDto(bankAccountService.freezeAccount(id));
    }

    public BankAccountDetailedViewDto unfreezeAccount(Long id) {
        return bankAccountMapper.mapToDetailedDto(bankAccountService.unfreezeAccount(id));
    }

    public BankAccountDetailedViewDto closeAccount(Long id) {
        return bankAccountMapper.mapToDetailedDto(bankAccountService.closeAccount(id));
    }

    public BankAccountDetailedViewDto creditAccount(Long id, BigDecimal amount) {
        return bankAccountMapper.mapToDetailedDto(bankAccountService.creditAccount(id, amount));
    }

    public BankAccountDetailedViewDto debitAccount(Long id, BigDecimal amount) {
        return bankAccountMapper.mapToDetailedDto(bankAccountService.debitAccount(id, amount));
    }
}
