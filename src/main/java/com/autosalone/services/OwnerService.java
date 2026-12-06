package com.autosalone.services;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.in.dtos.requests.OwnerRequest;
import com.autosalone.adapters.in.dtos.responses.OwnerListResponse;
import com.autosalone.adapters.in.dtos.responses.OwnerResponse;
import com.autosalone.application.ports.out.ForStoringAuthTokens;
import com.autosalone.application.ports.out.ForStoringOwners;
import com.autosalone.application.ports.out.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.Owner;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class OwnerService {

    @Inject
    private ForStoringOwners ownerRepository;

    @Inject
    private ForStoringUsers userRepository;

    @Inject
    private ForStoringAuthTokens authTokenRepository;

    @Inject
    private Clock clock;

    // read

    public Owner getOwnerById(UUID id) {
        return ownerRepository.getOwnerById(id);
    }

    private boolean hasActiveInvitation(Owner owner) {
        Instant now = Instant.now(clock);
        return authTokenRepository
                .findByUserAndType(owner, TokenType.REGISTRATION)
                .map(token -> !token.isExpired(now))
                .orElse(false);
    }

    public OwnerResponse getOwnerResponseById(UUID id) {
        Owner owner = getOwnerById(id);
        boolean hasActiveInvitation = hasActiveInvitation(owner);
        return OwnerResponse.fromEntity(owner, hasActiveInvitation);
    }

    public List<OwnerListResponse> getOwners(Boolean isActive) {
        return ownerRepository.findOwners(isActive).stream()
                .map(OwnerListResponse::fromEntity)
                .toList();
    }

    // write

    @Transactional
    public OwnerResponse addOwner(OwnerRequest request) {

        if (request.email() != null && userRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalStateException("This email is already in use");
        }

        Owner owner = new Owner.OwnerBuilder()
                .setFirstName(request.firstName())
                .setLastName(request.lastName())
                .setPhoneNumber(request.phoneNumber())
                .setEmail(request.email())
                .build();

        ownerRepository.save(owner);
        return OwnerResponse.fromEntity(owner, false);
    }

    @Transactional
    public OwnerResponse updateOwner(UUID id, OwnerRequest request) {
        Owner owner = getOwnerById(id);
        boolean hasActiveInvitation = hasActiveInvitation(owner);

        if (request.email() == null && (owner.isActive() || owner.getPassword() != null)) {
            throw new IllegalStateException("Cannot remove the email, the user is active");
        }

        if (request.email() != null && !owner.hasSameEmail(request.email())) {
            userRepository.findByEmail(request.email()).ifPresent(existing -> {
                throw new IllegalStateException("This email is already in use");
            });
        }

        owner.setFirstName(request.firstName());
        owner.setLastName(request.lastName());
        owner.setPhoneNumber(request.phoneNumber());
        owner.setEmail(request.email());

        ownerRepository.save(owner);
        return OwnerResponse.fromEntity(owner, hasActiveInvitation);
    }
}
