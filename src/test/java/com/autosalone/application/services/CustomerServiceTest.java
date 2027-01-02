package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.CustomerRequest;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringCustomers;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.Customer;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Mock
    private ForGettingCurrentTime timeProvider;

    @Mock
    private ForStoringCustomers customerRepository;

    @Mock
    private ForStoringUsers userRepository;

    @Mock
    private ForStoringAuthTokens authTokenRepository;

    @InjectMocks
    private CustomerService customerService;

    private UUID customerId;
    private Customer mockCustomer;
    private CustomerRequest customerRequest;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        mockCustomer = mock(Customer.class);

        customerRequest = new CustomerRequest(
                "Mario",
                "Rossi",
                "3331234567",
                "mario.rossi@example.com",
                "Roma",
                "00100",
                "RSSMRA80A01H501Z",
                null);
    }

    // read

    @Test
    void getCustomerById_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.hasValidToken(mockCustomer, TokenType.REGISTRATION, NOW)).thenReturn(true);
        UserOutput<Customer> output = customerService.getCustomerById(customerId);
        assertNotNull(output);
        assertEquals(mockCustomer, output.user());
        assertEquals(true, output.hasActiveInvitation());
    }

    @Test
    void getCustomers_Success() {
        when(customerRepository.findCustomers("Mario", true)).thenReturn(List.of(mockCustomer));
        when(mockCustomer.getId()).thenReturn(customerId);

        List<Customer> customers = customerService.getCustomers("Mario", true);

        assertEquals(1, customers.size());
        assertEquals(customerId, customers.get(0).getId());
        verify(customerRepository).findCustomers("Mario", true);
    }

    // write

    @Test
    void addCustomer_Success() {
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.empty());

        UserOutput<Customer> output = customerService.addCustomer(customerRequest.toInput());

        assertNotNull(output);
        assertFalse(output.hasActiveInvitation());
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void addCustomer_WhenEmailAlreadyInUse_ThrowsException() {
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.of(mockCustomer));

        assertThrows(IllegalStateException.class, () -> {
            customerService.addCustomer(customerRequest.toInput());
        });

        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_Success_SameEmail() {
        when(timeProvider.now()).thenReturn(NOW);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(mockCustomer.hasSameEmail(customerRequest.email())).thenReturn(true);

        assertDoesNotThrow(() -> customerService.updateCustomer(customerId, customerRequest.toInput()));

        verify(userRepository, never()).findByEmail(anyString());
        verify(mockCustomer).setFirstName("Mario");
        verify(mockCustomer).setLastName("Rossi");
        verify(customerRepository).save(mockCustomer);
    }

    @Test
    void updateCustomer_Success_DifferentEmail() {
        when(timeProvider.now()).thenReturn(NOW);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> customerService.updateCustomer(customerId, customerRequest.toInput()));

        verify(userRepository).findByEmail(customerRequest.email());
        verify(mockCustomer).setEmail(customerRequest.email());
        verify(customerRepository).save(mockCustomer);
    }

    @Test
    void updateCustomer_WhenDifferentEmailAlreadyInUse_ThrowsException() {
        when(timeProvider.now()).thenReturn(NOW);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(mockCustomer.hasSameEmail(customerRequest.email())).thenReturn(false);

        Customer anotherCustomer = mock(Customer.class);
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.of(anotherCustomer));

        assertThrows(IllegalStateException.class, () -> {
            customerService.updateCustomer(customerId, customerRequest.toInput());
        });
        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_WhenNullEmailForActiveCustomer_ThrowsException() {
        when(timeProvider.now()).thenReturn(NOW);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(mockCustomer.isActive()).thenReturn(true);
        customerRequest = new CustomerRequest(
                "Mario",
                "Rossi",
                "3331234567",
                null,
                "Roma",
                "00100",
                "RSSMRA80A01H501Z",
                null);

        assertThrows(IllegalStateException.class, () -> {
            customerService.updateCustomer(customerId, customerRequest.toInput());
        });

        verify(customerRepository, never()).save(any());
    }
}