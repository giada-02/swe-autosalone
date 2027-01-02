package com.autosalone.application.ports.driving.auth_token;

import java.time.Instant;
import java.util.UUID;

public interface ForManagingAuthTokens {

    public void sendRegistrationToken(UUID userId, Instant now);

    public void sendPasswordResetToken(String email, Instant now);

    public int deleteExpiredAuthTokens(Instant now);
}