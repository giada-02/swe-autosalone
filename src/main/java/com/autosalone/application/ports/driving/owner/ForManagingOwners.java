package com.autosalone.application.ports.driving.owner;

import java.time.Instant;
import java.util.UUID;

import com.autosalone.application.inputs.OwnerInput;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Owner;

public interface ForManagingOwners {
    public UserOutput<Owner> addOwner(OwnerInput input);

    public UserOutput<Owner> updateOwner(UUID id, OwnerInput input, Instant now);
}