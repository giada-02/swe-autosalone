package com.autosalone.application.services;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.inputs.OwnerInput;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringOwners;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.application.ports.driving.owner.ForGettingOwners;
import com.autosalone.application.ports.driving.owner.ForManagingOwners;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.Owner;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class OwnerService implements ForGettingOwners, ForManagingOwners {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringOwners ownerRepository;

    @Inject
    private ForStoringUsers userRepository;

    @Inject
    private ForStoringAuthTokens authTokenRepository;

    // read

    @Override
    public UserOutput<Owner> getOwnerById(UUID id) {
        Instant now = timeProvider.now();
        Owner owner = ownerRepository.getOwnerById(id);
        return new UserOutput<>(owner, authTokenRepository.hasValidToken(owner, TokenType.REGISTRATION, now));
    }

    @Override
    public List<Owner> getOwners(Boolean isActive) {
        return ownerRepository.findOwners(isActive);
    }

    // write

    @Override
    @Transactional
    public UserOutput<Owner> addOwner(OwnerInput input) {

        if (input.email() != null && userRepository.findByEmail(input.email()).isPresent()) {
            throw new IllegalStateException("This email is already in use");
        }

        Owner owner = new Owner.OwnerBuilder()
                .setFirstName(input.firstName())
                .setLastName(input.lastName())
                .setPhoneNumber(input.phoneNumber())
                .setEmail(input.email())
                .build();

        ownerRepository.save(owner);
        return new UserOutput<>(owner, false);
    }

    @Override
    @Transactional
    public UserOutput<Owner> updateOwner(UUID id, OwnerInput input) {
        Instant now = timeProvider.now();
        Owner owner = ownerRepository.getOwnerById(id);

        if (input.email() == null && (owner.isActive() || owner.getPassword() != null)) {
            throw new IllegalStateException("Cannot remove the email, the user is active");
        }

        if (input.email() != null && !owner.hasSameEmail(input.email())) {
            userRepository.findByEmail(input.email()).ifPresent(existing -> {
                throw new IllegalStateException("This email is already in use");
            });
        }

        owner.setFirstName(input.firstName());
        owner.setLastName(input.lastName());
        owner.setPhoneNumber(input.phoneNumber());
        owner.setEmail(input.email());

        ownerRepository.save(owner);
        return new UserOutput<>(owner, authTokenRepository.hasValidToken(owner, TokenType.REGISTRATION, now));
    }
}