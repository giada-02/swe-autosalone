package com.autosalone.application.inputs;

import java.time.LocalDate;
import java.time.Period;

public record DeadlineInput(
        String reason,
        LocalDate dueDate,
        Period recurrence,
        boolean recalculateFromCompletion) {
}