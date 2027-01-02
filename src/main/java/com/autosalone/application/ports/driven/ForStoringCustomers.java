package com.autosalone.application.ports.driven;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.models.Customer;

public interface ForStoringCustomers {

    public Optional<Customer> findById(UUID id);

    public default Customer getCustomerById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer not found of id: " + id));
    }

    public List<Customer> findCustomers(String keyword, Boolean isActive);

    public Customer save(Customer customer);
}