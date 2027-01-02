package com.autosalone.application.ports.driven;

import java.time.Instant;
import java.time.LocalDate;

public interface ForGettingCurrentTime {

    public LocalDate today();

    public Instant now();
}