package com.autosalone.application.outputs;

import com.autosalone.domain.models.Deadline;

public record DeadlineCompletionResult(Deadline completedDeadline, Deadline nextDeadline) {
}