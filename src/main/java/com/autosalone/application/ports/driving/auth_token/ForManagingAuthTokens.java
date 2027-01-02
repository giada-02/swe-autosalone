package com.autosalone.application.ports.driving.auth_token;

import java.util.UUID;

public interface ForManagingAuthTokens {

    public void sendRegistrationToken(UUID userId);

    public void sendPasswordResetToken(String email);

    public int deleteExpiredAuthTokens();
}