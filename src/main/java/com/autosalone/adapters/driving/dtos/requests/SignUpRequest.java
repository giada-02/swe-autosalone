package com.autosalone.adapters.driving.dtos.requests;

import jakarta.validation.constraints.NotBlank;

public record SignUpRequest(
        @NotBlank String token,
        @NotBlank String newPassword) {
}