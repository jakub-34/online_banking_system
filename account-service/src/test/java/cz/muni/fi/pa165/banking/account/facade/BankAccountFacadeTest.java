package cz.muni.fi.pa165.banking.account.facade;

import cz.muni.fi.pa165.banking.account.api.BankAccountBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountCreateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.integration.AuditClient;
import cz.muni.fi.pa165.banking.account.mappers.BankAccountMapper;
import cz.muni.fi.pa165.banking.account.service.BankAccountService;
import cz.muni.fi.pa165.banking.account.service.CustomerService;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class BankAccountFacadeTest {

    @Mock
    private BankAccountService bankAccountService;

    @Mock
    private CustomerService customerService;

    @Mock
    private BankAccountMapper bankAccountMapper;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private BankAccountFacade bankAccountFacade;

    @Test
    void findById_accountFound_returnsDetailedDto() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(bankAccountService.findById(TestDataFactory.ACCOUNT_ID)).thenReturn(account);
        Mockito.when(bankAccountMapper.mapToDetailedDto(account)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.findById(TestDataFactory.ACCOUNT_ID);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void findByCustomerId_accountsExist_returnsBasicDtoList() {
        List<BankAccount> accounts = List.of(TestDataFactory.bankAccountEntity());
        List<BankAccountBasicViewDto> expectedDtos = List.of(TestDataFactory.bankAccountBasicViewDto());

        Mockito.when(bankAccountService.findByCustomerId(TestDataFactory.CUSTOMER_ID)).thenReturn(accounts);
        Mockito.when(bankAccountMapper.mapToBasicDtoList(accounts)).thenReturn(expectedDtos);

        List<BankAccountBasicViewDto> result = bankAccountFacade.findByCustomerId(TestDataFactory.CUSTOMER_ID);

        assertThat(result).hasSize(1);
    }

    @Test
    void createAccount_validDto_returnsDetailedDto() {
        BankAccountCreateDto createDto = new BankAccountCreateDto();
        createDto.setCustomerId(TestDataFactory.CUSTOMER_ID);
        createDto.setCurrencyCode("CZK");

        Customer customer = TestDataFactory.customerEntity();
        BankAccount entity = TestDataFactory.bankAccountEntity();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(customerService.findById(TestDataFactory.CUSTOMER_ID)).thenReturn(customer);
        Mockito.when(bankAccountMapper.mapToEntity(createDto)).thenReturn(entity);
        Mockito.when(bankAccountService.createAccount(entity)).thenReturn(entity);
        Mockito.when(bankAccountMapper.mapToDetailedDto(entity)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.createAccount(createDto);

        assertThat(result).isEqualTo(expectedDto);
        Mockito.verify(customerService).findById(TestDataFactory.CUSTOMER_ID);
    }

    @Test
    void freezeAccount_activeAccount_returnsFrozenDto() {
        BankAccount frozenAccount = TestDataFactory.frozenBankAccountEntity();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(bankAccountService.freezeAccount(TestDataFactory.ACCOUNT_ID)).thenReturn(frozenAccount);
        Mockito.when(bankAccountMapper.mapToDetailedDto(frozenAccount)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.freezeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void unfreezeAccount_frozenAccount_returnsActiveDto() {
        BankAccount activeAccount = TestDataFactory.bankAccountEntity();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(bankAccountService.unfreezeAccount(TestDataFactory.ACCOUNT_ID)).thenReturn(activeAccount);
        Mockito.when(bankAccountMapper.mapToDetailedDto(activeAccount)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.unfreezeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void closeAccount_zeroBalanceAccount_returnsClosedDto() {
        BankAccount closedAccount = TestDataFactory.bankAccountEntityWithZeroBalance();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(bankAccountService.closeAccount(TestDataFactory.ACCOUNT_ID)).thenReturn(closedAccount);
        Mockito.when(bankAccountMapper.mapToDetailedDto(closedAccount)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.closeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void creditAccount_activeAccount_returnsUpdatedDto() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(bankAccountService.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500)))
                .thenReturn(account);
        Mockito.when(bankAccountMapper.mapToDetailedDto(account)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.creditAccount(
                TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500));

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void debitAccount_activeAccount_returnsUpdatedDto() {
        BankAccount account = TestDataFactory.bankAccountEntity();
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();

        Mockito.when(bankAccountService.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200)))
                .thenReturn(account);
        Mockito.when(bankAccountMapper.mapToDetailedDto(account)).thenReturn(expectedDto);

        BankAccountDetailedViewDto result = bankAccountFacade.debitAccount(
                TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200));

        assertThat(result).isEqualTo(expectedDto);
    }
}
