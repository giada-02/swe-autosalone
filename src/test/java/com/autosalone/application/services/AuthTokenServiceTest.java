package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.ports.out.ForSendingEmails;
import com.autosalone.application.ports.out.ForStoringAuthTokens;
import com.autosalone.application.ports.out.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;

@ExtendWith(MockitoExtension.class)
class AuthTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Mock
    private ForStoringAuthTokens authTokenRepository;

    @Mock
    private ForStoringUsers userRepository;

    @Mock
    private ForSendingEmails emailSender;

    @InjectMocks
    private AuthTokenService authTokenService;

    private UUID userId;
    private User mockUser;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        mockUser = mock(User.class);
    }

    @Test
    void sendRegistrationToken_GeneratesRegistrationToken() {
        String email = "test@email.com";
        when(userRepository.getUserById(userId)).thenReturn(mockUser);
        when(mockUser.getEmail()).thenReturn(email);
        when(mockUser.isActive()).thenReturn(false);

        authTokenService.sendRegistrationToken(userId, NOW);

        verify(authTokenRepository).save(any(AuthToken.class));
        verify(emailSender).sendRegistrationInvite(eq(email), anyString());
    }

    @Test
    void sendPasswordResetToken_GeneratesPasswordResetToken() {
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.getEmail()).thenReturn(email);
        when(mockUser.isActive()).thenReturn(true);

        authTokenService.sendPasswordResetToken(email, NOW);

        verify(authTokenRepository).save(any(AuthToken.class));
        verify(emailSender).sendPasswordReset(eq(email), anyString());
    }

    @Test
    void sendPasswordResetToken_UserNotFound_DoesNothing() {
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        authTokenService.sendPasswordResetToken(email, NOW);

        verify(authTokenRepository, never()).save(any(AuthToken.class));
        verify(emailSender, never()).sendPasswordReset(eq(email), anyString());
    }

    @Test
    void sendPasswordResetToken_WithinCooldown_ReturnsNull() {
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.isActive()).thenReturn(true);

        AuthToken existingToken = mock(AuthToken.class);
        when(existingToken.getCreatedAt()).thenReturn(NOW.minus(3, ChronoUnit.MINUTES));
        when(authTokenRepository.findByUserAndType(mockUser, TokenType.PASSWORD_RESET))
                .thenReturn(Optional.of(existingToken));

        authTokenService.sendPasswordResetToken(email, NOW);

        verify(authTokenRepository, never()).delete(any());
        verify(authTokenRepository, never()).save(any());
    }

    @Test
    void sendPasswordResetToken_AfterCooldown_ReplacesExistingToken() {
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.isActive()).thenReturn(true);

        AuthToken existingToken = mock(AuthToken.class);
        when(existingToken.getCreatedAt()).thenReturn(NOW.minus(6, ChronoUnit.MINUTES));
        when(authTokenRepository.findByUserAndType(mockUser, TokenType.PASSWORD_RESET))
                .thenReturn(Optional.of(existingToken));

        authTokenService.sendPasswordResetToken(email, NOW);

        verify(authTokenRepository).delete(existingToken);
        verify(authTokenRepository).save(any(AuthToken.class));
    }

    @Test
    void validateToken_WhenValid_Success() {
        String tokenString = "secure_token_123";
        AuthToken validToken = new AuthToken(tokenString, mockUser, TokenType.PASSWORD_RESET,
                NOW.plus(2, ChronoUnit.HOURS));

        when(authTokenRepository.findByToken(tokenString)).thenReturn(Optional.of(validToken));

        AuthToken result = authTokenService.validateToken(tokenString, TokenType.PASSWORD_RESET, NOW);

        assertEquals(validToken, result);
    }

    @Test
    void validateToken_WhenInvalid_NotFound() {
        String tokenString = "invalid_token";
        when(authTokenRepository.findByToken(tokenString)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> authTokenService.validateToken(tokenString, TokenType.REGISTRATION, NOW));
    }

    @Test
    void validateToken_WhenTokenTypeIsInvalid_ThrowsException() {
        String tokenString = "secure_token_123";
        AuthToken resetToken = new AuthToken(tokenString, mockUser, TokenType.PASSWORD_RESET,
                NOW.plus(2, ChronoUnit.HOURS));

        when(authTokenRepository.findByToken(tokenString)).thenReturn(Optional.of(resetToken));

        assertThrows(IllegalArgumentException.class,
                () -> authTokenService.validateToken(tokenString, TokenType.REGISTRATION, NOW));
    }

    @Test
    void validateToken_WhenExpired_ThrowsException() {
        String tokenString = "secure_token_123";
        AuthToken expiredToken = new AuthToken(tokenString, mockUser, TokenType.REGISTRATION,
                NOW.minus(1, ChronoUnit.HOURS));

        when(authTokenRepository.findByToken(tokenString)).thenReturn(Optional.of(expiredToken));

        assertThrows(IllegalArgumentException.class,
                () -> authTokenService.validateToken(tokenString, TokenType.REGISTRATION, NOW));
    }

    @Test
    void deleteToken_Success() {
        AuthToken mockToken = mock(AuthToken.class);

        authTokenService.deleteToken(mockToken);

        verify(authTokenRepository).delete(mockToken);
    }

    @Test
    void deleteExpiredAuthTokens_ReturnsDeletedCount() {
        int expectedDeletedCount = 5;
        when(authTokenRepository.deleteAllExpiredTokens(NOW)).thenReturn(expectedDeletedCount);

        int actualDeletedCount = authTokenService.deleteExpiredAuthTokens(NOW);

        assertEquals(expectedDeletedCount, actualDeletedCount);
        verify(authTokenRepository).deleteAllExpiredTokens(NOW);
    }
}