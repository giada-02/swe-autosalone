package com.autosalone.application.ports.driving.customer;

import java.util.List;
import java.util.UUID;

import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Customer;

public interface ForGettingCustomers {

    public UserOutput<Customer> getCustomerById(UUID id);

    public List<Customer> getCustomers(String keyword, Boolean isActive);
}