package cz.muni.fi.pa165.banking.account.rest;

import cz.muni.fi.pa165.banking.account.api.BalanceUpdateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountCreateDto;
import cz.muni.fi.pa165.banking.account.api.BankAccountDetailedViewDto;
import cz.muni.fi.pa165.banking.account.facade.BankAccountFacade;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class BankAccountRestControllerTest {

    @Mock
    private BankAccountFacade bankAccountFacade;

    @InjectMocks
    private BankAccountRestController bankAccountRestController;

    @Test
    void findById_accountFound_returnsOkWithDetailedDto() {
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.findById(TestDataFactory.ACCOUNT_ID)).thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.findById(TestDataFactory.ACCOUNT_ID);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }

    @Test
    void findByCustomerId_accountsExist_returnsListOfBasicDtos() {
        List<BankAccountBasicViewDto> expectedDtos = List.of(TestDataFactory.bankAccountBasicViewDto());
        Mockito.when(bankAccountFacade.findByCustomerId(TestDataFactory.CUSTOMER_ID)).thenReturn(expectedDtos);

        List<BankAccountBasicViewDto> result =
                bankAccountRestController.findByCustomerId(TestDataFactory.CUSTOMER_ID);

        assertThat(result).hasSize(1);
    }

    @Test
    void createAccount_validDto_returnsCreatedWithDetailedDto() {
        BankAccountCreateDto createDto = new BankAccountCreateDto();
        createDto.setCustomerId(TestDataFactory.CUSTOMER_ID);
        createDto.setCurrencyCode("CZK");

        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.createAccount(createDto)).thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.createAccount(createDto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }

    @Test
    void freezeAccount_activeAccount_returnsOkWithFrozenDto() {
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.freezeAccount(TestDataFactory.ACCOUNT_ID)).thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.freezeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void unfreezeAccount_frozenAccount_returnsOkWithActiveDto() {
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.unfreezeAccount(TestDataFactory.ACCOUNT_ID)).thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.unfreezeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void closeAccount_zeroBalanceAccount_returnsOkWithClosedDto() {
        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.closeAccount(TestDataFactory.ACCOUNT_ID)).thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.closeAccount(TestDataFactory.ACCOUNT_ID);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void creditAccount_validAmount_returnsOk() {
        BalanceUpdateDto dto = new BalanceUpdateDto();
        dto.setAmount(BigDecimal.valueOf(500));

        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.creditAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(500)))
                .thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.creditAccount(TestDataFactory.ACCOUNT_ID, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }

    @Test
    void debitAccount_validAmount_returnsOk() {
        BalanceUpdateDto dto = new BalanceUpdateDto();
        dto.setAmount(BigDecimal.valueOf(200));

        BankAccountDetailedViewDto expectedDto = TestDataFactory.bankAccountDetailedViewDto();
        Mockito.when(bankAccountFacade.debitAccount(TestDataFactory.ACCOUNT_ID, BigDecimal.valueOf(200)))
                .thenReturn(expectedDto);

        ResponseEntity<BankAccountDetailedViewDto> response =
                bankAccountRestController.debitAccount(TestDataFactory.ACCOUNT_ID, dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expectedDto);
    }
}
