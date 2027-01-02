package com.autosalone.application.ports.driving.user;

import java.util.UUID;

import com.autosalone.domain.models.User;

public interface ForManagingUsers {

    public void updatePassword(UUID userId, String rawCurrentPassword, String rawNewPassword);

    public void deactivateUser(UUID userId);

    public boolean verifyPassword(String rawPassword, String hashedDatabasePassword);

    public User login(String email, String rawPassword);

    public void completeRegistration(String tokenString, String newPassword);

    public void completePasswordReset(String tokenString, String newPassword);
}