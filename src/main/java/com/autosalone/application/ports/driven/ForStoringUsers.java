package com.autosalone.application.ports.driven;

import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.models.User;

public interface ForStoringUsers {

    public Optional<User> findById(UUID id);

    public default User getUserById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found of id: " + id));
    }

    public Optional<User> findByEmail(String email);

    public default User getUserByEmail(String email) {
        return findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found of email: " + email));
    }

    public long countActiveOwners();

    public User save(User user);

    public void delete(User user);
}