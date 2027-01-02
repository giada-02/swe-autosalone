package com.autosalone.application.ports.driving.deadline;

import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.DeadlineInput;
import com.autosalone.application.outputs.DeadlineCompletionResult;
import com.autosalone.domain.models.Deadline;

public interface ForManagingDeadlines {

    public DeadlineCompletionResult completeDeadline(UUID deadlineId, LocalDate completionDate, String notes);

    public Deadline updateDeadline(UUID deadlineId, DeadlineInput input);

    public void deleteDeadline(UUID id);
}