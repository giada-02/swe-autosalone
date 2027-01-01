package com.autosalone.application.outputs;

import com.autosalone.domain.models.User;

public record UserOutput<T extends User>(
        T user,
        boolean hasActiveInvitation) {
}