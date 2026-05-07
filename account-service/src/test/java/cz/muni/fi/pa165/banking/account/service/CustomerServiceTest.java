package cz.muni.fi.pa165.banking.account.service;

import cz.muni.fi.pa165.banking.account.data.model.Customer;
import cz.muni.fi.pa165.banking.account.data.repository.CustomerRepository;
import cz.muni.fi.pa165.banking.account.exceptions.ResourceNotFoundException;
import cz.muni.fi.pa165.banking.account.metrics.AccountMetricsService;
import cz.muni.fi.pa165.banking.account.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountMetricsService metrics;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void findById_customerFound_returnsCustomer() {
        Customer customer = TestDataFactory.customerEntity();
        Mockito.when(customerRepository.findById(TestDataFactory.CUSTOMER_ID))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.findById(TestDataFactory.CUSTOMER_ID);

        assertThat(result).isEqualTo(customer);
    }

    @Test
    void findById_customerNotFound_throwsResourceNotFoundException() {
        Mockito.when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found with id: 99");
    }

    @Test
    void findAll_customersExist_returnsAllCustomers() {
        List<Customer> customers = List.of(TestDataFactory.customerEntity());
        Mockito.when(customerRepository.findAll()).thenReturn(customers);

        List<Customer> result = customerService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).isEqualTo(customers.getFirst());
    }

    @Test
    void findByEmail_customerFound_returnsCustomer() {
        Customer customer = TestDataFactory.customerEntity();
        Mockito.when(customerRepository.findByEmail(TestDataFactory.CUSTOMER_EMAIL))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.findByEmail(TestDataFactory.CUSTOMER_EMAIL);

        assertThat(result).isEqualTo(customer);
    }

    @Test
    void findByEmail_customerNotFound_throwsResourceNotFoundException() {
        Mockito.when(customerRepository.findByEmail("nonexistent@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.findByEmail("nonexistent@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found with email");
    }

    @Test
    void createCustomer_validCustomer_savesAndReturnsCustomer() {
        Customer customer = TestDataFactory.customerEntity();
        Mockito.when(customerRepository.findByEmail(customer.getEmail()))
                .thenReturn(Optional.empty());
        Mockito.when(customerRepository.save(customer)).thenReturn(customer);

        Customer result = customerService.createCustomer(customer);

        assertThat(result).isEqualTo(customer);
        Mockito.verify(customerRepository).save(customer);
    }

    @Test
    void createCustomer_duplicateEmail_throwsIllegalArgumentException() {
        Customer customer = TestDataFactory.customerEntity();
        Mockito.when(customerRepository.findByEmail(customer.getEmail()))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> customerService.createCustomer(customer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");

        Mockito.verify(customerRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void updateCustomer_validUpdate_returnsUpdatedCustomer() {
        Customer existing = TestDataFactory.customerEntity();
        Customer updatedData = TestDataFactory.customerEntity();
        updatedData.setFirstName("Jane");

        Mockito.when(customerRepository.findById(TestDataFactory.CUSTOMER_ID))
                .thenReturn(Optional.of(existing));
        Mockito.when(customerRepository.save(existing)).thenReturn(existing);

        Customer result = customerService.updateCustomer(TestDataFactory.CUSTOMER_ID, updatedData);

        assertThat(result.getFirstName()).isEqualTo("Jane");
    }

    @Test
    void updateCustomer_duplicateEmail_throwsIllegalArgumentException() {
        Customer existing = TestDataFactory.customerEntity();
        Customer updatedData = TestDataFactory.customerEntity();
        updatedData.setEmail("other@example.com");

        Customer otherCustomer = new Customer("Other", "Person", "other@example.com");

        Mockito.when(customerRepository.findById(TestDataFactory.CUSTOMER_ID))
                .thenReturn(Optional.of(existing));
        Mockito.when(customerRepository.findByEmail("other@example.com"))
                .thenReturn(Optional.of(otherCustomer));

        assertThatThrownBy(() -> customerService.updateCustomer(TestDataFactory.CUSTOMER_ID, updatedData))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void deleteCustomer_customerExists_deletesCustomer() {
        Customer customer = TestDataFactory.customerEntity();
        Mockito.when(customerRepository.findById(TestDataFactory.CUSTOMER_ID))
                .thenReturn(Optional.of(customer));

        customerService.deleteCustomer(TestDataFactory.CUSTOMER_ID);

        Mockito.verify(customerRepository).deleteById(TestDataFactory.CUSTOMER_ID);
    }

    @Test
    void deleteCustomer_customerNotFound_throwsResourceNotFoundException() {
        Mockito.when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.deleteCustomer(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
