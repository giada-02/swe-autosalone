package com.autosalone.application.ports.in.user;

import java.time.Instant;
import java.util.UUID;

import com.autosalone.domain.models.User;

public interface ForManagingUsers {

    public void updatePassword(UUID userId, String rawCurrentPassword, String rawNewPassword, Instant now);

    public void activateUser(UUID userId, String rawNewPassword);

    public void deactivateUser(UUID userId, Instant now);

    public boolean verifyPassword(String rawPassword, String hashedDatabasePassword);

    public User login(String email, String rawPassword);

    public void completeRegistration(String tokenString, String newPassword, Instant now);

    public void completePasswordReset(String tokenString, String newPassword, Instant now);
}