package cz.muni.fi.pa165.banking.account.service;

import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Autowired
    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    public Customer findByEmail(String email) {
        return customerRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with email: " + email));
    }

    public Customer createCustomer(Customer customer) {
        if (customer.getEmail() != null && customerRepository.findByEmail(customer.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Customer with email " + customer.getEmail() + " already exists");
        }
        return customerRepository.save(customer);
    }

    public Customer updateCustomer(Long id, Customer updatedCustomer) {
        Customer existing = findById(id);

        if (updatedCustomer.getEmail() != null && !updatedCustomer.getEmail().equals(existing.getEmail())) {
            if (customerRepository.findByEmail(updatedCustomer.getEmail()).isPresent()) {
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

    public void deleteCustomer(Long id) {
        findById(id);
        customerRepository.deleteById(id);
    }
}
