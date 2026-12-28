package com.autosalone.application.outputs;

import com.autosalone.domain.models.Deadline;

public record DeadlineOutput(
        Deadline deadline,
        boolean includeNotes) {
}