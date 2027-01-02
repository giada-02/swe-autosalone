package com.autosalone.application.ports.driving.user;

import java.util.UUID;

import com.autosalone.domain.models.User;

public interface ForGettingUsers {

    public User getUserById(UUID id);

    public User getUserByEmail(String email);
}