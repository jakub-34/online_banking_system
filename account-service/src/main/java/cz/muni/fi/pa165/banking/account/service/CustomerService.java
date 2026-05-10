package cz.muni.fi.pa165.banking.account.service;

import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.metrics.AccountMetricsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AccountMetricsService metrics;

    @Autowired
    public CustomerService(CustomerRepository customerRepository, AccountMetricsService metrics) {
        this.customerRepository = customerRepository;
        this.metrics = metrics;
    }

    @Transactional(readOnly = true)
    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Customer findByEmail(String email) {
        return customerRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with email: " + email));
    }

    @Transactional
    public Customer createCustomer(Customer customer) {
        if (customer.getEmail() == null) {
            metrics.operationFailed();
            throw new IllegalArgumentException("Customer email must not be null");
        }
        if (customerRepository.findByEmail(customer.getEmail()).isPresent()) {
            metrics.operationFailed();
            throw new IllegalArgumentException("Customer with email " + customer.getEmail() + " already exists");
        }
        Customer saved = customerRepository.save(customer);
        metrics.customerCreated();
        return saved;
    }

    @Transactional
    public Customer updateCustomer(Long id, Customer updatedCustomer) {
        Customer existing = findById(id);

        if (updatedCustomer.getEmail() == null) {
            metrics.operationFailed();
            throw new IllegalArgumentException("Customer email must not be null");
        }
        if (!updatedCustomer.getEmail().equals(existing.getEmail())) {
            if (customerRepository.findByEmail(updatedCustomer.getEmail()).isPresent()) {
                metrics.operationFailed();
                throw new IllegalArgumentException(
                        "Customer with email " + updatedCustomer.getEmail() + " already exists");
            }
        }

        existing.setFirstName(updatedCustomer.getFirstName());
        existing.setLastName(updatedCustomer.getLastName());
        existing.setEmail(updatedCustomer.getEmail());
        existing.setDateOfBirth(updatedCustomer.getDateOfBirth());
        existing.setPhone(updatedCustomer.getPhone());
        existing.setAddress(updatedCustomer.getAddress());
        existing.setPreferredCurrency(updatedCustomer.getPreferredCurrency());

        return customerRepository.save(existing);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        findById(id);
        customerRepository.deleteById(id);
        metrics.customerDeleted();
    }
}
