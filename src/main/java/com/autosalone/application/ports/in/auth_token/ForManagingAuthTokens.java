package com.autosalone.application.ports.in.auth_token;

import java.time.Instant;
import java.util.UUID;

import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;

public interface ForManagingAuthTokens {

    public void sendRegistrationToken(UUID userId, Instant now);

    public void sendPasswordResetToken(String email, Instant now);

    public AuthToken validateToken(String tokenString, TokenType expectedType, Instant now);

    public void deleteToken(AuthToken token);

    public int deleteExpiredAuthTokens(Instant now);
}