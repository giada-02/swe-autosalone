package com.autosalone.services;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.exceptions.UnauthorizedException;
import com.autosalone.application.ports.in.auth_token.ForRemovingTokens;
import com.autosalone.application.ports.in.auth_token.ForValidatingTokens;
import com.autosalone.application.ports.out.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.Owner;
import com.autosalone.domain.models.User;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.identitystore.PasswordHash;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserService {

    @Inject
    private ForStoringUsers userRepository;

    @Inject
    private ForValidatingTokens authoTokenValidation;

    @Inject
    private ForRemovingTokens authoTokenRemoval;

    @Inject
    private PasswordHash passwordHash;

    @Inject
    private Clock clock;

    // read

    public User getUserById(UUID id) {
        return userRepository.getUserById(id);
    }

    public User getUserByEmail(String email) {
        return userRepository.getUserByEmail(email);
    }

    // write

    @Transactional
    public void updatePassword(UUID userId, String rawCurrentPassword, String rawNewPassword) {
        Instant now = Instant.now(clock);
        User user = getUserById(userId);

        boolean isCurrentPasswordCorrect = verifyPassword(rawCurrentPassword, user.getPassword());

        if (!isCurrentPasswordCorrect) {
            throw new ForbiddenException("The current password is wrong");
        }

        String hashedPassword = passwordHash.generate(rawNewPassword.toCharArray());
        user.setPassword(hashedPassword);
        user.invalidateTokens(now);
        userRepository.save(user);
    }

    @Transactional
    public void activateUser(UUID userId, String rawNewPassword) {
        User user = getUserById(userId);

        if (user.getPassword() != null) {
            throw new IllegalStateException("The user has already been configured");
        }

        String hashedPassword = passwordHash.generate(rawNewPassword.toCharArray());
        user.setPassword(hashedPassword);
        user.activate();

        userRepository.save(user);
    }

    @Transactional
    public void deactivateUser(UUID userId) {
        User user = getUserById(userId);
        if (user instanceof Owner && user.isActive() && userRepository.countActiveOwners() <= 1) {
            throw new IllegalStateException("Cannot deactivate the last active owner");
        }
        user.deactivate();
        user.setPassword(null);
        user.invalidateTokens(Instant.now(clock));

        userRepository.save(user);
    }

    // security

    public boolean verifyPassword(String rawPassword, String hashedDatabasePassword) {
        return passwordHash.verify(rawPassword.toCharArray(), hashedDatabasePassword);
    }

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

    @Transactional
    public void completeRegistration(String tokenString, String newPassword) {

        AuthToken token = authoTokenValidation.validateToken(tokenString, TokenType.REGISTRATION);

        activateUser(token.getUser().getId(), newPassword);

        authoTokenRemoval.deleteToken(token);
    }

    @Transactional
    public void completePasswordReset(String tokenString, String newPassword) {
        Instant now = Instant.now(clock);
        AuthToken token = authoTokenValidation.validateToken(tokenString, TokenType.PASSWORD_RESET);

        User user = token.getUser();
        String hashedPassword = passwordHash.generate(newPassword.toCharArray());
        user.setPassword(hashedPassword);
        user.invalidateTokens(now);
        userRepository.save(user);

        authoTokenRemoval.deleteToken(token);
    }
}