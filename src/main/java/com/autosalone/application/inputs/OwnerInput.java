package com.autosalone.application.inputs;

public record OwnerInput(
        String firstName,
        String lastName,
        String phoneNumber,
        String email) {
}