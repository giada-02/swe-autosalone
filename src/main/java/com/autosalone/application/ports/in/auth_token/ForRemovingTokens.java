package com.autosalone.application.ports.in.auth_token;

import com.autosalone.domain.models.AuthToken;

public interface ForRemovingTokens {

    public void deleteToken(AuthToken token);

    public int deleteExpiredAuthTokens();
}