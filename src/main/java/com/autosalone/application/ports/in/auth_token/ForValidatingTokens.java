package com.autosalone.application.ports.in.auth_token;

import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;

public interface ForValidatingTokens {

    public AuthToken validateToken(String tokenString, TokenType expectedType);
}