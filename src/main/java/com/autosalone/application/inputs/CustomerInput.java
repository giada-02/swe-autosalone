package com.autosalone.application.inputs;

public record CustomerInput(
        String firstName,
        String lastName,
        String phoneNumber,
        String email,
        String residenceCity,
        String zipCode,
        String fiscalCode,
        String vatNumber) {
}