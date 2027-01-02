package com.autosalone.application.ports.driving.owner;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Owner;

public interface ForGettingOwners {

    public UserOutput<Owner> getOwnerById(UUID id, Instant now);

    public List<Owner> getOwners(Boolean isActive);
}