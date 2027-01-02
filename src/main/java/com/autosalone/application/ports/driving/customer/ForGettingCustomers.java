package com.autosalone.application.ports.driving.customer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Customer;

public interface ForGettingCustomers {

    public UserOutput<Customer> getCustomerById(UUID id, Instant now);

    public List<Customer> getCustomers(String keyword, Boolean isActive);
}