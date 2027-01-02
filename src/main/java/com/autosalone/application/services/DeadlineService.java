package com.autosalone.application.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.autosalone.application.inputs.DeadlineInput;
import com.autosalone.application.outputs.DeadlineCompletionResult;
import com.autosalone.application.outputs.DeadlineOutput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringDeadlines;
import com.autosalone.application.ports.driven.ForStoringOwners;
import com.autosalone.application.ports.driving.deadline.ForGettingDeadlines;
import com.autosalone.application.ports.driving.deadline.ForManagingDeadlines;
import com.autosalone.domain.models.Deadline;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class DeadlineService implements ForGettingDeadlines, ForManagingDeadlines {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringDeadlines deadlineRepository;

    @Inject
    private ForStoringOwners ownerRepository;

    // read

    @Override
    public Deadline getDeadlineById(UUID id) {
        return deadlineRepository.getDeadlineById(id);
    }

    @Override
    public List<DeadlineOutput> getDeadlinesByVehicleId(UUID vehicleId, boolean completed, UUID currentUserId,
            boolean isOwner) {
        List<Deadline> deadlines = completed
                ? deadlineRepository.findHistoryByVehicleId(vehicleId)
                : deadlineRepository.findPendingByVehicleId(vehicleId);

        Set<UUID> authorIds = deadlines.stream()
                .map(Deadline::getUpdatedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<UUID> ownerAuthorIds = isOwner && !authorIds.isEmpty()
                ? ownerRepository.filterOwnerIds(authorIds)
                : Set.of();

        return deadlines.stream().map(deadline -> {
            UUID updatedBy = deadline.getUpdatedBy();
            boolean includeNotes = isOwner ? updatedBy == null || ownerAuthorIds.contains(updatedBy)
                    : currentUserId.equals(updatedBy);
            return new DeadlineOutput(deadline, includeNotes);
        }).toList();
    }

    @Override
    public List<Deadline> getUrgentDeadlines(LocalDate upToDate) {
        LocalDate today = timeProvider.today();
        if (upToDate == null) {
            upToDate = today.plusDays(30); // default: scadenze dei prossimi 30 giorni
        }
        return deadlineRepository.findUrgentDeadlines(upToDate);
    }

    // write

    @Override
    @Transactional
    public DeadlineCompletionResult completeDeadline(UUID deadlineId, LocalDate completionDate, String notes) {
        Deadline deadline = getDeadlineById(deadlineId);

        Deadline nextRecurrence = deadline.complete(completionDate, notes);
        deadlineRepository.save(deadline);

        if (nextRecurrence != null) {
            deadlineRepository.save(nextRecurrence);
        }

        return new DeadlineCompletionResult(deadline, nextRecurrence);
    }

    @Override
    @Transactional
    public Deadline updateDeadline(UUID deadlineId, DeadlineInput input) {
        Deadline deadline = getDeadlineById(deadlineId);

        deadline.setReason(input.reason());
        deadline.setDueDate(input.dueDate());
        deadline.setRecurrence(input.recurrence());
        deadline.setRecalculateFromCompletion(input.recalculateFromCompletion());

        deadlineRepository.save(deadline);
        return deadline;
    }

    @Override
    @Transactional
    public void deleteDeadline(UUID id) {
        Deadline deadline = getDeadlineById(id);
        deadlineRepository.delete(deadline);
    }
}