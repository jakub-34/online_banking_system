package cz.muni.fi.pa165.banking.account.data.repository;

import cz.muni.fi.pa165.banking.account.data.model.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void save_validCustomer_persistsAndGeneratesId() {
        Customer customer = new Customer("John", "Doe", "john@example.com");

        Customer saved = customerRepository.save(customer);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("john@example.com");
    }

    @Test
    void findById_existingCustomer_returnsCustomer() {
        Customer customer = new Customer("John", "Doe", "john@example.com");
        Customer saved = customerRepository.save(customer);

        Optional<Customer> found = customerRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getFirstName()).isEqualTo("John");
    }

    @Test
    void findById_nonExistingCustomer_returnsEmpty() {
        Optional<Customer> found = customerRepository.findById(999L);

        assertThat(found).isEmpty();
    }

    @Test
    void findByEmail_existingEmail_returnsCustomer() {
        Customer customer = new Customer("John", "Doe", "john@example.com");
        customerRepository.save(customer);

        Optional<Customer> found = customerRepository.findByEmail("john@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getLastName()).isEqualTo("Doe");
    }

    @Test
    void findByEmail_nonExistingEmail_returnsEmpty() {
        Optional<Customer> found = customerRepository.findByEmail("nonexistent@example.com");

        assertThat(found).isEmpty();
    }

    @Test
    void findByLastName_matchingCustomers_returnsList() {
        customerRepository.save(new Customer("John", "Doe", "john@example.com"));
        customerRepository.save(new Customer("Jane", "Doe", "jane@example.com"));
        customerRepository.save(new Customer("Bob", "Smith", "bob@example.com"));

        List<Customer> result = customerRepository.findByLastName("Doe");

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(c -> c.getLastName().equals("Doe"));
    }

    @Test
    void findByLastName_noMatches_returnsEmptyList() {
        customerRepository.save(new Customer("John", "Doe", "john@example.com"));

        List<Customer> result = customerRepository.findByLastName("Smith");

        assertThat(result).isEmpty();
    }

    @Test
    void findByPreferredCurrency_matchingCustomers_returnsList() {
        Customer czk = new Customer("John", "Doe", "john@example.com");
        czk.setPreferredCurrency("CZK");
        customerRepository.save(czk);

        Customer eur = new Customer("Jane", "Doe", "jane@example.com");
        eur.setPreferredCurrency("EUR");
        customerRepository.save(eur);

        Customer czk2 = new Customer("Bob", "Smith", "bob@example.com");
        czk2.setPreferredCurrency("CZK");
        customerRepository.save(czk2);

        List<Customer> result = customerRepository.findByPreferredCurrency("CZK");

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(c -> c.getPreferredCurrency().equals("CZK"));
    }

    @Test
    void findByPreferredCurrency_noMatches_returnsEmptyList() {
        Customer czk = new Customer("John", "Doe", "john@example.com");
        czk.setPreferredCurrency("CZK");
        customerRepository.save(czk);

        List<Customer> result = customerRepository.findByPreferredCurrency("USD");

        assertThat(result).isEmpty();
    }

    @Test
    void deleteById_existingCustomer_removesCustomer() {
        Customer customer = new Customer("John", "Doe", "john@example.com");
        Customer saved = customerRepository.save(customer);

        customerRepository.deleteById(saved.getId());

        assertThat(customerRepository.findById(saved.getId())).isEmpty();
    }

    @Test
    void findAll_multipleCustomers_returnsAll() {
        customerRepository.save(new Customer("John", "Doe", "john@example.com"));
        customerRepository.save(new Customer("Jane", "Doe", "jane@example.com"));

        List<Customer> result = customerRepository.findAll();

        assertThat(result).hasSize(2);
    }
}
