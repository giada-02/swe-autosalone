package com.autosalone.application.ports.driven;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.models.Owner;

public interface ForStoringOwners {

    public Optional<Owner> findById(UUID id);

    public default Owner getOwnerById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Owner not found of id: " + id));
    }

    public List<Owner> findOwners(Boolean isActive);

    public Set<UUID> filterOwnerIds(Set<UUID> userIds);

    public Owner save(Owner owner);
}
