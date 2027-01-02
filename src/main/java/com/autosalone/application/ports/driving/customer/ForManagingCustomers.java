package com.autosalone.application.ports.driving.customer;

import java.time.Instant;
import java.util.UUID;

import com.autosalone.application.inputs.CustomerInput;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Customer;

public interface ForManagingCustomers {
    public UserOutput<Customer> addCustomer(CustomerInput input);

    public UserOutput<Customer> updateCustomer(UUID id, CustomerInput input, Instant now);
}