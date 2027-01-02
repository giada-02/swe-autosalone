package com.autosalone.adapters.driving.web.dtos.responses;

import java.util.UUID;

import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Owner;

public record OwnerResponse(
        UUID id,
        String firstName,
        String lastName,
        String phoneNumber,
        String email,
        boolean isActive,
        boolean hasActiveInvitation) {

    public static OwnerResponse fromOutput(UserOutput<Owner> output) {
        Owner owner = output.user();

        if (owner == null)
            return null;

        return new OwnerResponse(
                owner.getId(),
                owner.getFirstName(),
                owner.getLastName(),
                owner.getPhoneNumber(),
                owner.getEmail(),
                owner.isActive(),
                output.hasActiveInvitation());
    }
}