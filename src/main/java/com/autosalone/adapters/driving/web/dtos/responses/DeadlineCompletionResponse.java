package com.autosalone.adapters.driving.web.dtos.responses;

import java.time.LocalDate;

import com.autosalone.application.outputs.DeadlineCompletionResult;

public record DeadlineCompletionResponse(
        DeadlineResponse completedDeadline,
        DeadlineResponse nextDeadline) {

    public static DeadlineCompletionResponse fromResult(DeadlineCompletionResult deadlines,
            LocalDate today) {

        return new DeadlineCompletionResponse(
                DeadlineResponse.fromEntity(deadlines.completedDeadline(), today),
                DeadlineResponse.fromEntity(deadlines.nextDeadline(), today));
    }
}