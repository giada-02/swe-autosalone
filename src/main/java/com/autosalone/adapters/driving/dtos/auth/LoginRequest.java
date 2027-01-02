package com.autosalone.adapters.driving.dtos.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank @Email(message = "must have a valid format") String email,
        @NotBlank String password) {
}
