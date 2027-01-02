package com.autosalone.adapters.driving.web.dtos.responses;

import java.util.UUID;

import com.autosalone.domain.models.Owner;

public record OwnerListResponse(
        UUID id,
        String firstName,
        String lastName,
        String phoneNumber,
        String email,
        boolean isActive) {

    public static OwnerListResponse fromEntity(Owner owner) {
        if (owner == null)
            return null;

        return new OwnerListResponse(
                owner.getId(),
                owner.getFirstName(),
                owner.getLastName(),
                owner.getPhoneNumber(),
                owner.getEmail(),
                owner.isActive());
    }
}