package com.autosalone.application.services;

import java.time.Instant;
import java.util.UUID;

import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.exceptions.UnauthorizedException;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForHashingPasswords;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.application.ports.driving.user.ForGettingUsers;
import com.autosalone.application.ports.driving.user.ForManagingUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.Owner;
import com.autosalone.domain.models.User;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserService implements ForGettingUsers, ForManagingUsers {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringUsers userRepository;

    @Inject
    private ForStoringAuthTokens authTokenRepository;

    @Inject
    private ForHashingPasswords passwordHasher;

    // read

    @Override
    public User getUserById(UUID id) {
        return userRepository.getUserById(id);
    }

    @Override
    public User getUserByEmail(String email) {
        return userRepository.getUserByEmail(email);
    }

    // write

    @Override
    @Transactional
    public void updatePassword(UUID userId, String rawCurrentPassword, String rawNewPassword) {
        Instant now = timeProvider.now();
        User user = userRepository.getUserById(userId);

        boolean isCurrentPasswordCorrect = verifyPassword(rawCurrentPassword, user.getPassword());

        if (!isCurrentPasswordCorrect) {
            throw new ForbiddenException("The current password is wrong");
        }

        String hashedPassword = passwordHasher.generate(rawNewPassword.toCharArray());
        user.setPassword(hashedPassword);
        user.invalidateTokens(now);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void deactivateUser(UUID userId) {
        Instant now = timeProvider.now();
        User user = userRepository.getUserById(userId);
        if (user instanceof Owner && user.isActive() && userRepository.countActiveOwners() <= 1) {
            throw new IllegalStateException("Cannot deactivate the last active owner");
        }
        user.deactivate();
        user.setPassword(null);
        user.invalidateTokens(now);

        userRepository.save(user);
    }

    // security

    @Override
    public boolean verifyPassword(String rawPassword, String hashedDatabasePassword) {
        return passwordHasher.verify(rawPassword.toCharArray(), hashedDatabasePassword);
    }

    @Override
    public User login(String email, String rawPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (user.getPassword() == null) {
            throw new UnauthorizedException("Invalid credentials");
        }

        boolean isPasswordCorrect = verifyPassword(rawPassword, user.getPassword());
        if (!isPasswordCorrect) {
            throw new UnauthorizedException("Invalid credentials");
        }

        if (!user.isActive()) {
            throw new ForbiddenException(
                    "This user is inactive, must activate to login");
        }

        return user;
    }

    @Override
    @Transactional
    public void completeRegistration(String tokenString, String newPassword) {
        Instant now = timeProvider.now();
        AuthToken token = authTokenRepository.getToken(tokenString);
        token.validateToken(TokenType.REGISTRATION, now);

        User user = userRepository.getUserById(token.getUser().getId());

        if (user.getPassword() != null) {
            throw new IllegalStateException("The user has already been configured");
        }

        String hashedPassword = passwordHasher.generate(newPassword.toCharArray());
        user.setPassword(hashedPassword);
        user.activate();

        userRepository.save(user);

        authTokenRepository.delete(token);
    }

    @Override
    @Transactional
    public void completePasswordReset(String tokenString, String newPassword) {
        Instant now = timeProvider.now();
        AuthToken token = authTokenRepository.getToken(tokenString);
        token.validateToken(TokenType.PASSWORD_RESET, now);

        User user = token.getUser();
        String hashedPassword = passwordHasher.generate(newPassword.toCharArray());
        user.setPassword(hashedPassword);
        user.invalidateTokens(now);
        userRepository.save(user);

        authTokenRepository.delete(token);
    }
}