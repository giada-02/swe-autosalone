package com.autosalone.adapters.driven.security;

import at.favre.lib.crypto.bcrypt.BCrypt;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;

import com.autosalone.application.ports.driven.ForHashingPasswords;

@ApplicationScoped
public class BCryptPasswordHasher implements ForHashingPasswords {

    private static final int COST_FACTOR = 12;

    public void initialize(Map<String, String> parameters) {
        // No external configuration needed
    }

    @Override
    public String generate(char[] password) {
        // BCrypt automatically generates a secure 16-byte salt
        // and bakes the cost factor directly into the output string
        return BCrypt.withDefaults().hashToString(COST_FACTOR, password);
    }

    @Override
    public boolean verify(char[] password, String hashedPassword) {
        // The verifier automatically reads the cost factor and salt
        // straight from the stored hash string in the database
        return BCrypt.verifyer().verify(password, hashedPassword).verified;
    }
}