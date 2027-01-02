package com.autosalone.adapters.driving.web.dtos.requests;

import com.autosalone.application.inputs.CustomerInput;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String firstName,
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String lastName,
        @NotBlank @Size(min = 8, message = "cannot be under 8 characters") @Size(max = 20, message = "cannot exceed 20 characters") @Pattern(regexp = "^\\+?[0-9\\s\\-]+$", message = "contains invalid characters (only numbers, spaces, hyphens and + allowed)") String phoneNumber,
        @Email(message = "must have a valid format") @Size(max = 255, message = "cannot exceed 255 characters") String email,
        @Size(max = 255, message = "cannot exceed 255 characters") String residenceCity,
        @Pattern(regexp = "^[0-9]{5}$", message = "must be exactly 5 digits") String zipCode,
        @Pattern(regexp = "^([a-zA-Z0-9]{16}|[0-9]{11})$", message = "must be 16 alphanumeric characters or 11 digits") String fiscalCode,
        @Pattern(regexp = "^[0-9]{11}$", message = "must be exactly 11 digits") String vatNumber) {

    public CustomerInput toInput() {
        return new CustomerInput(this.firstName,
                this.lastName,
                this.phoneNumber,
                this.email,
                this.residenceCity,
                this.zipCode,
                this.fiscalCode,
                this.vatNumber);
    }
}