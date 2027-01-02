package com.autosalone.application.ports.driving.owner;

import java.util.List;
import java.util.UUID;

import com.autosalone.application.outputs.UserOutput;
import com.autosalone.domain.models.Owner;

public interface ForGettingOwners {

    public UserOutput<Owner> getOwnerById(UUID id);

    public List<Owner> getOwners(Boolean isActive);
}