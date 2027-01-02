package com.autosalone.adapters.driving.web.dtos.requests;

import jakarta.validation.constraints.NotBlank;

public record SignUpRequest(
        @NotBlank String token,
        @NotBlank String newPassword) {
}