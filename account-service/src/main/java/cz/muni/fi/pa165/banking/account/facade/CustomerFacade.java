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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerFacade {

    private final CustomerService customerService;
    private final BankAccountService bankAccountService;
    private final CustomerMapper customerMapper;
    private final AuditClient auditClient;

    public CustomerFacade(CustomerService customerService,
                          BankAccountService bankAccountService,
                          CustomerMapper customerMapper,
                          AuditClient auditClient) {
        this.customerService = customerService;
        this.bankAccountService = bankAccountService;
        this.customerMapper = customerMapper;
        this.auditClient = auditClient;
    }

    @Transactional(readOnly = true)
    public CustomerDetailedViewDto findById(Long id) {
        Customer customer = customerService.findById(id);
        return customerMapper.mapToDetailedDto(customer);
    }

    @Transactional(readOnly = true)
    public List<CustomerBasicViewDto> findAll() {
        return customerMapper.mapToBasicDtoList(customerService.findAll());
    }

    /**
     * Non-trivial business logic: Customer onboarding.
     * Creates the customer, validates email uniqueness, and automatically
     * creates a default bank account in the customer's preferred currency.
     */
    @Transactional
    public CustomerDetailedViewDto createCustomer(CustomerCreateDto dto) {
        Customer customer = customerMapper.mapToEntity(dto);
        Customer savedCustomer = customerService.createCustomer(customer);

        BankAccount defaultAccount = new BankAccount();
        defaultAccount.setCustomer(savedCustomer);
        defaultAccount.setCurrencyCode(
                dto.getPreferredCurrency() != null ? dto.getPreferredCurrency() : "CZK");
        BankAccount savedAccount = bankAccountService.createAccount(defaultAccount);

        auditClient.logAction("ACCOUNT", savedAccount.getId(), "CUSTOMER_CREATED", "account-service",
                "customerId: " + savedCustomer.getId());

        savedCustomer.getAccounts().add(savedAccount);
        return customerMapper.mapToDetailedDto(savedCustomer);
    }

    @Transactional
    public CustomerDetailedViewDto updateCustomer(Long id, CustomerCreateDto dto) {
        Customer updatedData = customerMapper.mapToEntity(dto);
        Customer updated = customerService.updateCustomer(id, updatedData);

        if (!updated.getAccounts().isEmpty()) {
            auditClient.logAction("ACCOUNT", updated.getAccounts().getFirst().getId(),
                    "CUSTOMER_UPDATED", "account-service", "customerId: " + id);
        }

        return customerMapper.mapToDetailedDto(updated);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = customerService.findById(id);
        List<BankAccount> accounts = customer.getAccounts();

        if (!accounts.isEmpty()) {
            auditClient.logAction("ACCOUNT", accounts.getFirst().getId(), "CUSTOMER_DELETED",
                    "account-service", "customerId: " + id);
        }

        customerService.deleteCustomer(id);
    }
}
