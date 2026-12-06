package com.autosalone.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.in.dtos.requests.CustomerRequest;
import com.autosalone.adapters.in.dtos.responses.CustomerListResponse;
import com.autosalone.adapters.in.dtos.responses.CustomerResponse;
import com.autosalone.application.ports.out.ForStoringAuthTokens;
import com.autosalone.application.ports.out.ForStoringCustomers;
import com.autosalone.application.ports.out.ForStoringUsers;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.Customer;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Spy
    private Clock clock = Clock.fixed(NOW, ClockProducer.TIME_ZONE_ID);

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
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        Customer response = customerService.getCustomerById(customerId);
        assertNotNull(response);
        assertEquals(mockCustomer, response);
    }

    @Test
    void getCustomerResponseById_Success() {
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.findByUserAndType(mockCustomer, TokenType.REGISTRATION)).thenReturn(Optional.empty());
        when(mockCustomer.getId()).thenReturn(customerId);

        CustomerResponse response = customerService.getCustomerResponseById(customerId);

        assertNotNull(response);
        assertEquals(customerId, response.id());
        assertFalse(response.hasActiveInvitation());
    }

    @Test
    void getCustomerResponseById_WithActiveInvitation_Success() {
        AuthToken activeToken = mock(AuthToken.class);
        when(activeToken.isExpired(NOW)).thenReturn(false);
        when(mockCustomer.getId()).thenReturn(customerId);

        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.findByUserAndType(mockCustomer, TokenType.REGISTRATION))
                .thenReturn(Optional.of(activeToken));

        CustomerResponse response = customerService.getCustomerResponseById(customerId);

        assertNotNull(response);
        assertEquals(customerId, response.id());
        assertTrue(response.hasActiveInvitation());
    }

    @Test
    void getCustomers_Success() {
        when(customerRepository.findCustomers("Mario", true)).thenReturn(List.of(mockCustomer));
        when(mockCustomer.getId()).thenReturn(customerId);

        List<CustomerListResponse> responses = customerService.getCustomers("Mario", true);

        assertEquals(1, responses.size());
        assertEquals(customerId, responses.get(0).id());
        verify(customerRepository).findCustomers("Mario", true);
    }

    // write

    @Test
    void addCustomer_Success() {
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.empty());

        CustomerResponse response = customerService.addCustomer(customerRequest);

        assertNotNull(response);
        assertFalse(response.hasActiveInvitation());
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void addCustomer_WhenEmailAlreadyInUse_ThrowsException() {
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.of(mockCustomer));

        assertThrows(IllegalStateException.class, () -> {
            customerService.addCustomer(customerRequest);
        });

        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_Success_SameEmail() {
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.findByUserAndType(mockCustomer, TokenType.REGISTRATION)).thenReturn(Optional.empty());
        when(mockCustomer.hasSameEmail(customerRequest.email())).thenReturn(true);

        assertDoesNotThrow(() -> customerService.updateCustomer(customerId, customerRequest));

        verify(userRepository, never()).findByEmail(anyString());

        verify(mockCustomer).setFirstName("Mario");
        verify(mockCustomer).setLastName("Rossi");
        verify(customerRepository).save(mockCustomer);
    }

    @Test
    void updateCustomer_Success_DifferentEmail() {
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.findByUserAndType(mockCustomer, TokenType.REGISTRATION)).thenReturn(Optional.empty());
        when(mockCustomer.getEmail()).thenReturn("vecchia.email@example.com");

        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> customerService.updateCustomer(customerId, customerRequest));

        verify(userRepository).findByEmail(customerRequest.email());

        verify(mockCustomer).setEmail(customerRequest.email());
        verify(customerRepository).save(mockCustomer);
    }

    @Test
    void updateCustomer_WhenDifferentEmailAlreadyInUse_ThrowsException() {
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.findByUserAndType(mockCustomer, TokenType.REGISTRATION)).thenReturn(Optional.empty());
        when(mockCustomer.hasSameEmail(customerRequest.email())).thenReturn(false);

        Customer anotherCustomer = mock(Customer.class);
        when(userRepository.findByEmail(customerRequest.email())).thenReturn(Optional.of(anotherCustomer));

        assertThrows(IllegalStateException.class, () -> {
            customerService.updateCustomer(customerId, customerRequest);
        });
        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_WhenNullEmailForActiveCustomer_ThrowsException() {
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(authTokenRepository.findByUserAndType(mockCustomer, TokenType.REGISTRATION)).thenReturn(Optional.empty());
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
            customerService.updateCustomer(customerId, customerRequest);
        });

        verify(customerRepository, never()).save(any());
    }
}