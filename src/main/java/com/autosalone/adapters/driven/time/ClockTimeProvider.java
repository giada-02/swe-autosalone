package com.autosalone.adapters.driven.time;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import com.autosalone.application.ports.driven.ForGettingCurrentTime;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ClockTimeProvider implements ForGettingCurrentTime {

    @Inject
    private Clock clock;

    @Override
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    @Override
    public Instant now() {
        return Instant.now(clock);
    }
}