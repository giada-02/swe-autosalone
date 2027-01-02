package com.autosalone.adapters.driven.persistence;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.models.Customer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerJpaRepositoryTest {

    private EntityManagerFactory emf;
    private EntityManager em;
    private CustomerJpaRepository repository;

    @BeforeEach
    public void setUp() {
        emf = Persistence.createEntityManagerFactory("autosalonePU-test");
        em = emf.createEntityManager();

        repository = new CustomerJpaRepository();
        repository.em = this.em;
    }

    @AfterEach
    public void tearDown() {
        if (em != null)
            em.close();
        if (emf != null)
            emf.close();
    }

    @Test
    public void saveCustomer_Success() {
        em.getTransaction().begin();
        Customer customer = new Customer.CustomerBuilder()
                .setFirstName("Mario")
                .setLastName("Rossi")
                .setEmail("mario@example.com")
                .setPhoneNumber("123456789")
                .setResidenceCity("Firenze")
                .build();

        repository.save(customer);
        em.getTransaction().commit();
        assertNotNull(customer.getId());

        em.clear(); // clear Hibernate cache to query the database

        Optional<Customer> found = repository.findById(customer.getId());
        assertTrue(found.isPresent());
        assertEquals("Mario", found.get().getFirstName()); // from users table
        assertEquals("Firenze", found.get().getResidenceCity()); // from customers table
    }

    @Test
    public void findById_NotFound() {
        Optional<Customer> found = repository.findById(UUID.randomUUID());
        assertTrue(found.isEmpty(), "Should be empty, the ID does not exist");
    }

    @Test
    public void getCustomerById_Success() {
        em.getTransaction().begin();
        Customer customer = saveCustomer("Mario", "Rossi", "mario@example.com", "111111");
        em.getTransaction().commit();
        em.clear();

        Customer found = repository.getCustomerById(customer.getId());
        assertNotNull(found);
    }

    @Test
    public void getCustomerById_NotFound_ThrowsException() {
        assertThrows(ResourceNotFoundException.class, () -> repository.getCustomerById(UUID.randomUUID()));
    }

    @Test
    public void findCustomers_WithDynamicFilters_ReturnsCorrectResults() {
        em.getTransaction().begin();
        Customer customer1 = saveCustomer("Mario", "Rossi", "mario@example.com", "111222");
        customer1.activate();
        Customer customer2 = saveCustomer("Luigi", "Verdi", "luigi@example.com", "555666");
        customer2.activate();
        saveCustomer("Giulia", "Rossi", "giulia.r@example.com", "333444");
        em.getTransaction().commit();
        em.clear();

        List<Customer> onlyKeyword = repository.findCustomers("rosSI", null); // case-insensitive
        assertEquals(2, onlyKeyword.size(), "Should find 2 customers with 'rossi' as first_name or last_name");

        List<Customer> onlyActive = repository.findCustomers(null, true);
        assertEquals(2, onlyActive.size(), "Should find 2 active customers");

        List<Customer> combined = repository.findCustomers("ros", true);
        assertEquals(1, combined.size(), "Should find only 1 active customer with 'rossi' as last_name");
        assertEquals("Mario", combined.get(0).getFirstName());

        List<Customer> noFilters = repository.findCustomers(null, null);
        assertEquals(3, noFilters.size(), "Without filters every customer should be found");
    }

    @Test
    public void saveCustomer_UpdateMerge_Success() {
        em.getTransaction().begin();
        Customer customer = saveCustomer("Luca", "Gialli", "luca@example.com", "222222");
        em.getTransaction().commit();

        UUID customerId = customer.getId();

        em.clear();
        em.getTransaction().begin();

        Customer customerToUpdate = repository.findById(customerId).get();
        customerToUpdate.setPhoneNumber("999999");

        repository.save(customerToUpdate); // em.merge()
        em.getTransaction().commit();
        em.clear();

        Customer updatedCustomer = repository.findById(customerId).get();
        assertEquals("999999", updatedCustomer.getPhoneNumber(), "Phone number should be updated");
    }

    @Test
    public void findCustomers_KeywordWithPercent_MatchesLiteralPercentOnly() {
        em.getTransaction().begin();
        saveCustomer("Mario", "Offerta 50%", "percent@example.com", "111111");
        saveCustomer("Luigi", "Offerta 500", "plain@example.com", "222222");
        em.getTransaction().commit();
        em.clear();

        // without escaping, "%50%%" would also match "Offerta 500"
        List<Customer> found = repository.findCustomers("50%", null);

        assertEquals(1, found.size(), "'%' must be searched as a literal character");
        assertEquals("Offerta 50%", found.get(0).getLastName());
    }

    @Test
    public void findCustomers_KeywordWithUnderscore_MatchesLiteralUnderscoreOnly() {
        em.getTransaction().begin();
        saveCustomer("Mario", "Rossi", "mario_rossi@example.com", "111111");
        saveCustomer("Luigi", "Verdi", "marioxrossi@example.com", "222222");
        em.getTransaction().commit();
        em.clear();

        // without escaping, "_" would match any single character, so also "oxr"
        List<Customer> found = repository.findCustomers("o_r", null);

        assertEquals(1, found.size(), "'_' must be searched as a literal character");
        assertEquals("mario_rossi@example.com", found.get(0).getEmail());
    }

    @Test
    public void findCustomers_KeywordWithBackslash_MatchesLiteralBackslashOnly() {
        em.getTransaction().begin();
        saveCustomer("Mario", "Rossi\\Bianchi", "backslash@example.com", "111111");
        saveCustomer("Luigi", "RossiBianchi", "plain@example.com", "222222");
        em.getTransaction().commit();
        em.clear();

        // without escaping, "i\B" would be "iB" and match the wrong customer
        List<Customer> found = repository.findCustomers("i\\B", null);

        assertEquals(1, found.size(), "'\\' must be searched as a literal character");
        assertEquals("Rossi\\Bianchi", found.get(0).getLastName());
    }

    private Customer saveCustomer(String firstName, String lastName, String email, String phoneNumber) {
        Customer customer = new Customer.CustomerBuilder()
                .setFirstName(firstName)
                .setLastName(lastName)
                .setEmail(email)
                .setPhoneNumber(phoneNumber)
                .setResidenceCity("Firenze")
                .build();
        repository.save(customer);
        return customer;
    }
}