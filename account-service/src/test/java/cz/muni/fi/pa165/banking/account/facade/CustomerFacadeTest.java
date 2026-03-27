package cz.muni.fi.pa165.banking.account.facade;

import cz.muni.fi.pa165.banking.account.api.CustomerBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.CustomerCreateDto;
import cz.muni.fi.pa165.banking.account.api.CustomerDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.integration.AuditClient;
import cz.muni.fi.pa165.banking.account.mappers.CustomerMapper;
import cz.muni.fi.pa165.banking.account.service.BankAccountService;
import cz.muni.fi.pa165.banking.account.service.CustomerService;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class CustomerFacadeTest {

    @Mock
    private CustomerService customerService;

    @Mock
    private BankAccountService bankAccountService;

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private AuditClient auditClient;

    @InjectMocks
    private CustomerFacade customerFacade;

    @Test
    void findById_customerFound_returnsDetailedDto() {
        Customer customer = TestDataFactory.customerEntity();
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        List<BankAccount> accounts = List.of(TestDataFactory.bankAccountEntity());

        Mockito.when(customerService.findById(TestDataFactory.CUSTOMER_ID)).thenReturn(customer);
        Mockito.when(bankAccountService.findByCustomerId(TestDataFactory.CUSTOMER_ID)).thenReturn(accounts);
        Mockito.when(customerMapper.mapToDetailedDto(customer)).thenReturn(expectedDto);

        CustomerDetailedViewDto result = customerFacade.findById(TestDataFactory.CUSTOMER_ID);

        assertThat(result).isEqualTo(expectedDto);
        Mockito.verify(customerService).findById(TestDataFactory.CUSTOMER_ID);
        Mockito.verify(bankAccountService).findByCustomerId(TestDataFactory.CUSTOMER_ID);
    }

    @Test
    void findAll_customersExist_returnsBasicDtoList() {
        List<Customer> customers = List.of(TestDataFactory.customerEntity());
        List<CustomerBasicViewDto> expectedDtos = List.of(TestDataFactory.customerBasicViewDto());

        Mockito.when(customerService.findAll()).thenReturn(customers);
        Mockito.when(customerMapper.mapToBasicDtoList(customers)).thenReturn(expectedDtos);

        List<CustomerBasicViewDto> result = customerFacade.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).isEqualTo(expectedDtos.getFirst());
    }

    @Test
    void createCustomer_validDto_createsCustomerAndDefaultAccount() {
        CustomerCreateDto createDto = TestDataFactory.customerCreateDto();
        Customer customerEntity = TestDataFactory.customerEntity();
        BankAccount savedAccount = TestDataFactory.bankAccountEntity();
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();

        Mockito.when(customerMapper.mapToEntity(createDto)).thenReturn(customerEntity);
        Mockito.when(customerService.createCustomer(customerEntity)).thenReturn(customerEntity);
        Mockito.when(bankAccountService.createAccount(any(BankAccount.class))).thenReturn(savedAccount);
        Mockito.when(customerMapper.mapToDetailedDto(customerEntity)).thenReturn(expectedDto);

        CustomerDetailedViewDto result = customerFacade.createCustomer(createDto);

        assertThat(result).isEqualTo(expectedDto);
        Mockito.verify(customerService).createCustomer(customerEntity);
        Mockito.verify(bankAccountService).createAccount(any(BankAccount.class));
    }

    @Test
    void updateCustomer_validDto_returnsUpdatedDetailedDto() {
        CustomerCreateDto updateDto = TestDataFactory.customerCreateDto();
        Customer customerEntity = TestDataFactory.customerEntity();
        CustomerDetailedViewDto expectedDto = TestDataFactory.customerDetailedViewDto();
        List<BankAccount> accounts = List.of(TestDataFactory.bankAccountEntity());

        Mockito.when(customerMapper.mapToEntity(updateDto)).thenReturn(customerEntity);
        Mockito.when(customerService.updateCustomer(TestDataFactory.CUSTOMER_ID, customerEntity))
                .thenReturn(customerEntity);
        Mockito.when(bankAccountService.findByCustomerId(TestDataFactory.CUSTOMER_ID)).thenReturn(accounts);
        Mockito.when(customerMapper.mapToDetailedDto(customerEntity)).thenReturn(expectedDto);

        CustomerDetailedViewDto result = customerFacade.updateCustomer(TestDataFactory.CUSTOMER_ID, updateDto);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void deleteCustomer_customerExists_deletesSuccessfully() {
        List<BankAccount> accounts = List.of(TestDataFactory.bankAccountEntity());
        Mockito.when(bankAccountService.findByCustomerId(TestDataFactory.CUSTOMER_ID)).thenReturn(accounts);
        Mockito.doNothing().when(customerService).deleteCustomer(TestDataFactory.CUSTOMER_ID);

        customerFacade.deleteCustomer(TestDataFactory.CUSTOMER_ID);

        Mockito.verify(customerService).deleteCustomer(TestDataFactory.CUSTOMER_ID);
    }
}
