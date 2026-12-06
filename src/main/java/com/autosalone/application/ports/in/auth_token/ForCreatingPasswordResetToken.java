package com.autosalone.application.ports.in.auth_token;

import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;

public interface ForCreatingPasswordResetToken {
    public AuthToken createPasswordResetToken(User user);
}
