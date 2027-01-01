package com.autosalone.application.services;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.ports.in.auth_token.ForManagingAuthTokens;
import com.autosalone.application.ports.out.ForSendingEmails;
import com.autosalone.application.ports.out.ForStoringAuthTokens;
import com.autosalone.application.ports.out.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class AuthTokenService implements ForManagingAuthTokens {

    @Inject
    private ForStoringAuthTokens authTokenRepository;

    @Inject
    private ForStoringUsers userRepository;

    @Inject
    private ForSendingEmails emailSender;

    private static final int REGISTRATION_TOKEN_EXPIRATION_HOURS = 48;
    private static final int RESET_TOKEN_EXPIRATION_HOURS = 2;
    private static final int COOLDOWN_MINUTES = 5;

    @Override
    @Transactional
    public void sendRegistrationToken(UUID userId, Instant now) {
        User user = userRepository.getUserById(userId);

        if (user.getEmail() == null) {
            throw new IllegalStateException(
                    "To send a registration invitation to the user, they must have an email address");
        }

        if (user.isActive() || user.getPassword() != null) {
            throw new IllegalStateException("The user has already completed the registration in the past");
        }

        Optional<AuthToken> maybeExistingToken = authTokenRepository.findByUserAndType(user, TokenType.REGISTRATION);
        if (maybeExistingToken.isPresent()) {
            AuthToken existingToken = maybeExistingToken.get();
            if (!existingToken.isExpired(now)) {
                throw new IllegalStateException(
                        "There's an active registration token already for this user, wait for its expiration");
            } else {
                authTokenRepository.delete(existingToken);
            }
        }

        String tokenString = generateSecureToken();
        Instant expiryDate = now.plus(REGISTRATION_TOKEN_EXPIRATION_HOURS, ChronoUnit.HOURS);

        AuthToken token = new AuthToken(tokenString, user, TokenType.REGISTRATION, expiryDate);
        authTokenRepository.save(token);

        emailSender.sendRegistrationInvite(user.getEmail(), token.getToken());
    }

    @Override
    @Transactional
    public void sendPasswordResetToken(String email, Instant now) {
        Optional<User> maybeUser = userRepository.findByEmail(email);

        if (maybeUser.isEmpty() || !maybeUser.get().isActive()) {
            return;
        }

        User user = maybeUser.get();

        Optional<AuthToken> maybeExistingToken = authTokenRepository.findByUserAndType(user, TokenType.PASSWORD_RESET);
        if (maybeExistingToken.isPresent()) {
            AuthToken existingToken = maybeExistingToken.get();

            Instant cooldownEnd = existingToken.getCreatedAt().plus(COOLDOWN_MINUTES, ChronoUnit.MINUTES);

            if (now.isBefore(cooldownEnd)) {
                return;
            }

            authTokenRepository.delete(existingToken);
        }

        String tokenString = generateSecureToken();
        Instant expiryDate = now.plus(RESET_TOKEN_EXPIRATION_HOURS, ChronoUnit.HOURS);

        AuthToken token = new AuthToken(tokenString, user, TokenType.PASSWORD_RESET, expiryDate);
        authTokenRepository.save(token);

        emailSender.sendPasswordReset(user.getEmail(), token.getToken());
    }

    @Override
    public AuthToken validateToken(String tokenString, TokenType expectedType, Instant now) {
        AuthToken token = authTokenRepository.findByToken(tokenString)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid or non-existent token"));

        if (token.getType() != expectedType) {
            throw new IllegalArgumentException("Invalid token type");
        }

        if (token.isExpired(now)) {
            throw new IllegalArgumentException("Expired token");
        }

        return token;
    }

    @Override
    @Transactional
    public void deleteToken(AuthToken token) {
        authTokenRepository.delete(token);
    }

    @Override
    @Transactional
    public int deleteExpiredAuthTokens(Instant now) {
        return authTokenRepository.deleteAllExpiredTokens(now);
    }

    /**
     * Genera una stringa casuale sicura a 256 bit e codificata in Base64 (URL
     * Safe).
     */
    private String generateSecureToken() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}