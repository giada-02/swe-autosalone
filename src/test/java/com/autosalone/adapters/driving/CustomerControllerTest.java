package com.autosalone.adapters.driving;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.net.URI;
import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.dtos.requests.CustomerRequest;
import com.autosalone.adapters.driving.dtos.responses.CustomerListResponse;
import com.autosalone.adapters.driving.dtos.responses.CustomerResponse;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driving.customer.ForGettingCustomers;
import com.autosalone.application.ports.driving.customer.ForManagingCustomers;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.models.Customer;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Spy
    private Clock clock = Clock.fixed(NOW, ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForGettingCustomers customerQueries;

    @Mock
    private ForManagingCustomers customerManager;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Principal principal;

    @InjectMocks
    private CustomerController customerController;

    private UUID customerId;
    private Customer mockCustomer;
    private UserOutput<Customer> mockCustomerOutput;

    private CustomerRequest customerRequest;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        mockCustomer = mock(Customer.class);
        mockCustomerOutput = new UserOutput<>(mockCustomer, true);

        customerRequest = new CustomerRequest("Mario", "Rossi", "12345", "test@test.com", "Roma", "00100", "CF", null);
    }

    @Test
    void getCustomers_Returns200AndList() {
        when(customerQueries.getCustomers("Mario", true)).thenReturn(List.of(mockCustomer));

        Response response = customerController.getCustomers("Mario", true);

        assertEquals(200, response.getStatus());
        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(CustomerListResponse.class, body.get(0));
        verify(customerQueries).getCustomers("Mario", true);
    }

    @Test
    void getCustomerById_AsOwner_Returns200() {
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(UUID.randomUUID().toString());
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);

        when(customerQueries.getCustomerById(customerId, NOW)).thenReturn(mockCustomerOutput);

        Response response = customerController.getCustomerById(customerId);

        assertEquals(200, response.getStatus());
    }

    @Test
    void getCustomerById_AsCustomer_WhenAccessingAnotherProfile_ThrowsForbiddenException() {
        UUID anotherCustomerId = UUID.randomUUID();

        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);

        assertThrows(ForbiddenException.class, () -> customerController.getCustomerById(anotherCustomerId));

        verify(customerQueries, never()).getCustomerById(anotherCustomerId, NOW);
    }

    @Test
    void addCustomer_Returns201AndLocationHeader() {
        when(mockCustomer.getId()).thenReturn(customerId);
        when(customerManager.addCustomer(customerRequest.toInput())).thenReturn(mockCustomerOutput);

        Response response = customerController.addCustomer(customerRequest);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/customers/" + customerId));
        assertInstanceOf(CustomerResponse.class, response.getEntity());
        verify(customerManager).addCustomer(customerRequest.toInput());
    }

    @Test
    void updateCustomer_Returns200AndCustomer() {
        when(customerManager.updateCustomer(customerId, customerRequest.toInput(), NOW)).thenReturn(mockCustomerOutput);

        Response response = customerController.updateCustomer(customerId, customerRequest);

        assertEquals(200, response.getStatus());
        assertInstanceOf(CustomerResponse.class, response.getEntity());
        verify(customerManager).updateCustomer(customerId, customerRequest.toInput(), NOW);
    }
}