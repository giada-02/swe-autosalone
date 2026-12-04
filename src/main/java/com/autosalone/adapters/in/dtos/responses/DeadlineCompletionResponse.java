package com.autosalone.adapters.in.dtos.responses;

public record DeadlineCompletionResponse(
        DeadlineResponse completedDeadline,
        DeadlineResponse nextDeadline) {
}
