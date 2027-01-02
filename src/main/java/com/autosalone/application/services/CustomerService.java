package com.autosalone.application.services;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.inputs.CustomerInput;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringCustomers;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.application.ports.driving.customer.ForGettingCustomers;
import com.autosalone.application.ports.driving.customer.ForManagingCustomers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.Customer;
import com.autosalone.utils.Utils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CustomerService implements ForGettingCustomers, ForManagingCustomers {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringCustomers customerRepository;

    @Inject
    private ForStoringUsers userRepository;

    @Inject
    private ForStoringAuthTokens authTokenRepository;

    // read

    @Override
    public UserOutput<Customer> getCustomerById(UUID id) {
        Instant now = timeProvider.now();
        Customer customer = customerRepository.getCustomerById(id);
        return new UserOutput<>(customer, authTokenRepository.hasValidToken(customer, TokenType.REGISTRATION, now));
    }

    @Override
    public List<Customer> getCustomers(String keyword, Boolean isActive) {
        String sanitizedKeyword = Utils.sanitizeLikeKeyword(keyword);
        return customerRepository.findCustomers(sanitizedKeyword, isActive);
    }

    // write

    @Override
    @Transactional
    public UserOutput<Customer> addCustomer(CustomerInput input) {

        if (input.email() != null && userRepository.findByEmail(input.email()).isPresent()) {
            throw new IllegalStateException("This email is already in use");
        }

        Customer customer = new Customer.CustomerBuilder()
                .setFirstName(input.firstName())
                .setLastName(input.lastName())
                .setPhoneNumber(input.phoneNumber())
                .setEmail(input.email())
                .setResidenceCity(input.residenceCity())
                .setZipCode(input.zipCode())
                .setFiscalCode(input.fiscalCode())
                .setVatNumber(input.vatNumber())
                .build();

        customerRepository.save(customer);
        return new UserOutput<>(customer, false);
    }

    @Override
    @Transactional
    public UserOutput<Customer> updateCustomer(UUID id, CustomerInput input) {
        Instant now = timeProvider.now();
        Customer customer = customerRepository.getCustomerById(id);

        if (input.email() == null && (customer.isActive() || customer.getPassword() != null)) {
            throw new IllegalStateException("Cannot remove the email, the user is active");
        }

        if (input.email() != null && !customer.hasSameEmail(input.email())) {
            userRepository.findByEmail(input.email()).ifPresent(existing -> {
                throw new IllegalStateException("This email is already in use");
            });
        }

        customer.setFirstName(input.firstName());
        customer.setLastName(input.lastName());
        customer.setPhoneNumber(input.phoneNumber());
        customer.setEmail(input.email());
        customer.setResidenceCity(input.residenceCity());
        customer.setZipCode(input.zipCode());
        customer.setFiscalCode(input.fiscalCode());
        customer.setVatNumber(input.vatNumber());

        customerRepository.save(customer);
        return new UserOutput<>(customer, authTokenRepository.hasValidToken(customer, TokenType.REGISTRATION, now));
    }
}