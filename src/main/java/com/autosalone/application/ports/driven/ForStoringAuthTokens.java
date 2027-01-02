package com.autosalone.application.ports.driven;

import java.time.Instant;
import java.util.Optional;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;

public interface ForStoringAuthTokens {

    public Optional<AuthToken> findByToken(String token);

    public default AuthToken getToken(String token) {
        return findByToken(token).orElseThrow(() -> new ResourceNotFoundException("Invalid or non-existent token"));
    }

    public Optional<AuthToken> findByUserAndType(User user, TokenType type);

    public void save(AuthToken token);

    public void delete(AuthToken token);

    public int deleteAllExpiredTokens(Instant now);

    public default boolean hasValidToken(User user, TokenType type, Instant now) {
        return findByUserAndType(user, type).map(token -> !token.isExpired(now)).orElse(false);
    }
}