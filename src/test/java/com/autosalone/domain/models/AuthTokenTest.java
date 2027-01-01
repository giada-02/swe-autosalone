package com.autosalone.domain.models;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.autosalone.domain.enums.TokenType;

class AuthTokenTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    private User user;

    @BeforeEach
    public void setUp() {
        this.user = new Customer.CustomerBuilder().setFirstName("Mario").setLastName("Rossi")
                .setPhoneNumber("3331234567").build();
    }

    @Test
    public void isExpired_ReturnsTrue_WhenDateIsInThePast() {
        Instant past = NOW.minus(1, ChronoUnit.HOURS);
        AuthToken token = new AuthToken("token_123", user, TokenType.REGISTRATION, past);

        assertTrue(token.isExpired(NOW), "The token must be expired");
    }

    @Test
    public void isExpired_ReturnsFalse_WhenDateIsInTheFuture() {
        Instant future = NOW.plus(1, ChronoUnit.HOURS);
        AuthToken token = new AuthToken("token_123", user, TokenType.REGISTRATION, future);

        assertFalse(token.isExpired(NOW), "The token should not be expired");
    }

    @Test
    public void validateToken_WhenValid_Success() {
        Instant future = NOW.plus(1, ChronoUnit.HOURS);
        AuthToken token = new AuthToken("token_123", user, TokenType.REGISTRATION, future);
        assertDoesNotThrow(() -> token.validateToken(TokenType.REGISTRATION, NOW));
    }

    @Test
    public void validateToken_WhenTokenTypeIsDifferent_ThrowsException() {
        Instant future = NOW.plus(1, ChronoUnit.HOURS);
        AuthToken token = new AuthToken("token_123", user, TokenType.PASSWORD_RESET, future);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> token.validateToken(TokenType.REGISTRATION, NOW));
        assertEquals("Invalid token type", exception.getMessage());
    }

    @Test
    public void validateToken_WhenExpired_ThrowsException() {
        Instant past = NOW.minus(1, ChronoUnit.HOURS);
        AuthToken token = new AuthToken("token_123", user, TokenType.REGISTRATION, past);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> token.validateToken(TokenType.REGISTRATION, NOW));
        assertEquals("Expired token", exception.getMessage());
    }
}