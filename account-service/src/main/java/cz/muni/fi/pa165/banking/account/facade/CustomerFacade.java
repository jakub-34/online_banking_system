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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerFacade {

    private final CustomerService customerService;
    private final BankAccountService bankAccountService;
    private final CustomerMapper customerMapper;
    private final AuditClient auditClient;

    @Autowired
    public CustomerFacade(CustomerService customerService,
                          BankAccountService bankAccountService,
                          CustomerMapper customerMapper,
                          AuditClient auditClient) {
        this.customerService = customerService;
        this.bankAccountService = bankAccountService;
        this.customerMapper = customerMapper;
        this.auditClient = auditClient;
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

        auditClient.logAction("ACCOUNT", savedAccount.getId(), "CUSTOMER_CREATED", "account-service",
                "customerId: " + savedCustomer.getId());

        savedCustomer.setAccounts(List.of(savedAccount));
        return customerMapper.mapToDetailedDto(savedCustomer);
    }

    public CustomerDetailedViewDto updateCustomer(Long id, CustomerCreateDto dto) {
        Customer updatedData = customerMapper.mapToEntity(dto);
        Customer updated = customerService.updateCustomer(id, updatedData);
        List<BankAccount> accounts = bankAccountService.findByCustomerId(id);
        updated.setAccounts(accounts);

        if (!accounts.isEmpty()) {
            auditClient.logAction("ACCOUNT", accounts.get(0).getId(), "CUSTOMER_UPDATED", "account-service",
                    "customerId: " + id);
        }

        return customerMapper.mapToDetailedDto(updated);
    }

    public void deleteCustomer(Long id) {
        List<BankAccount> accounts = bankAccountService.findByCustomerId(id);
        customerService.deleteCustomer(id);

        if (!accounts.isEmpty()) {
            auditClient.logAction("ACCOUNT", accounts.get(0).getId(), "CUSTOMER_DELETED", "account-service",
                    "customerId: " + id);
        }
    }
}
