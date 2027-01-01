package com.autosalone.application.ports.out;

import java.time.Instant;
import java.util.Optional;

import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;

public interface ForStoringAuthTokens {

    public Optional<AuthToken> findByToken(String token);

    public Optional<AuthToken> findByUserAndType(User user, TokenType type);

    public void save(AuthToken token);

    public void delete(AuthToken token);

    public int deleteAllExpiredTokens(Instant now);

    public default boolean hasValidToken(User user, TokenType type, Instant now) {
        return findByUserAndType(user, type).map(token -> !token.isExpired(now)).orElse(false);
    }
}