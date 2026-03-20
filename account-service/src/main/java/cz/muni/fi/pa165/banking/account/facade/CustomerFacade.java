package cz.muni.fi.pa165.banking.account.facade;

import cz.muni.fi.pa165.banking.account.api.CustomerBasicViewDto;
import cz.muni.fi.pa165.banking.account.api.CustomerCreateDto;
import cz.muni.fi.pa165.banking.account.api.CustomerDetailedViewDto;
import cz.muni.fi.pa165.banking.account.data.model.BankAccount;
import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.mappers.CustomerMapper;
import cz.muni.fi.pa165.banking.account.service.BankAccountService;
import cz.muni.fi.pa165.banking.account.service.CustomerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerFacade {

    private final CustomerService customerService;
    private final BankAccountService bankAccountService;
    private final CustomerMapper customerMapper;

    @Autowired
    public CustomerFacade(CustomerService customerService,
                          BankAccountService bankAccountService,
                          CustomerMapper customerMapper) {
        this.customerService = customerService;
        this.bankAccountService = bankAccountService;
        this.customerMapper = customerMapper;
    }

    public CustomerDetailedViewDto findById(Long id) {
        Customer customer = customerService.findById(id);
        customer.setAccounts(bankAccountService.findByCustomerId(id));
        return customerMapper.mapToDetailedDto(customer);
    }

    public List<CustomerBasicViewDto> findAll() {
        return customerMapper.mapToBasicDtoList(customerService.findAll());
    }

    /**
     * Non-trivial business logic: Customer onboarding.
     * Creates the customer, validates email uniqueness, and automatically
     * creates a default bank account in the customer's preferred currency.
     */
    public CustomerDetailedViewDto createCustomer(CustomerCreateDto dto) {
        Customer customer = customerMapper.mapToEntity(dto);
        Customer savedCustomer = customerService.createCustomer(customer);

        BankAccount defaultAccount = new BankAccount();
        defaultAccount.setCustomerId(savedCustomer.getId());
        defaultAccount.setCurrencyCode(
                dto.getPreferredCurrency() != null ? dto.getPreferredCurrency() : "CZK");
        BankAccount savedAccount = bankAccountService.createAccount(defaultAccount);

        savedCustomer.setAccounts(List.of(savedAccount));
        return customerMapper.mapToDetailedDto(savedCustomer);
    }

    public CustomerDetailedViewDto updateCustomer(Long id, CustomerCreateDto dto) {
        Customer updatedData = customerMapper.mapToEntity(dto);
        Customer updated = customerService.updateCustomer(id, updatedData);
        updated.setAccounts(bankAccountService.findByCustomerId(id));
        return customerMapper.mapToDetailedDto(updated);
    }

    public void deleteCustomer(Long id) {
        customerService.deleteCustomer(id);
    }
}
