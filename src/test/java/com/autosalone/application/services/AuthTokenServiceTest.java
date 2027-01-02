package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForSendingEmails;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;

@ExtendWith(MockitoExtension.class)
class AuthTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Mock
    private ForGettingCurrentTime timeProvider;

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
        when(timeProvider.now()).thenReturn(NOW);
        String email = "test@email.com";
        when(userRepository.getUserById(userId)).thenReturn(mockUser);
        when(mockUser.getEmail()).thenReturn(email);
        when(mockUser.isActive()).thenReturn(false);

        authTokenService.sendRegistrationToken(userId);

        verify(authTokenRepository).save(any(AuthToken.class));
        verify(emailSender).sendRegistrationInvite(eq(email), anyString());
    }

    @Test
    void sendPasswordResetToken_GeneratesPasswordResetToken() {
        when(timeProvider.now()).thenReturn(NOW);
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.getEmail()).thenReturn(email);
        when(mockUser.isActive()).thenReturn(true);

        authTokenService.sendPasswordResetToken(email);

        verify(authTokenRepository).save(any(AuthToken.class));
        verify(emailSender).sendPasswordReset(eq(email), anyString());
    }

    @Test
    void sendPasswordResetToken_UserNotFound_DoesNothing() {
        when(timeProvider.now()).thenReturn(NOW);
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        authTokenService.sendPasswordResetToken(email);

        verify(authTokenRepository, never()).save(any(AuthToken.class));
        verify(emailSender, never()).sendPasswordReset(eq(email), anyString());
    }

    @Test
    void sendPasswordResetToken_WithinCooldown_ReturnsNull() {
        when(timeProvider.now()).thenReturn(NOW);
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.isActive()).thenReturn(true);

        AuthToken existingToken = mock(AuthToken.class);
        when(existingToken.getCreatedAt()).thenReturn(NOW.minus(3, ChronoUnit.MINUTES));
        when(authTokenRepository.findByUserAndType(mockUser, TokenType.PASSWORD_RESET))
                .thenReturn(Optional.of(existingToken));

        authTokenService.sendPasswordResetToken(email);

        verify(authTokenRepository, never()).delete(any());
        verify(authTokenRepository, never()).save(any());
    }

    @Test
    void sendPasswordResetToken_AfterCooldown_ReplacesExistingToken() {
        when(timeProvider.now()).thenReturn(NOW);
        String email = "test@email.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.isActive()).thenReturn(true);

        AuthToken existingToken = mock(AuthToken.class);
        when(existingToken.getCreatedAt()).thenReturn(NOW.minus(6, ChronoUnit.MINUTES));
        when(authTokenRepository.findByUserAndType(mockUser, TokenType.PASSWORD_RESET))
                .thenReturn(Optional.of(existingToken));

        authTokenService.sendPasswordResetToken(email);

        verify(authTokenRepository).delete(existingToken);
        verify(authTokenRepository).save(any(AuthToken.class));
    }

    @Test
    void deleteExpiredAuthTokens_ReturnsDeletedCount() {
        when(timeProvider.now()).thenReturn(NOW);
        int expectedDeletedCount = 5;
        when(authTokenRepository.deleteAllExpiredTokens(NOW)).thenReturn(expectedDeletedCount);

        int actualDeletedCount = authTokenService.deleteExpiredAuthTokens();

        assertEquals(expectedDeletedCount, actualDeletedCount);
        verify(authTokenRepository).deleteAllExpiredTokens(NOW);
    }
}