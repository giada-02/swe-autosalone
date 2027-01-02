package com.autosalone.adapters.driving.web.dtos.responses;

import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.proxy.HibernateProxy;

import com.autosalone.domain.models.Deadline;

public record DeadlineResponse(
        UUID id,
        String reason,
        String dueDate,
        UUID vehicleId,
        String recurrence,
        boolean recalculateFromCompletion,
        boolean isCompleted,
        String completionDate,
        String notes,
        boolean isExpired) {

    public static DeadlineResponse fromEntity(Deadline deadline, boolean includeNotes, LocalDate today) {
        if (deadline == null)
            return null;

        UUID extractedVehicleId = null;

        if (deadline.getVehicle() != null) {
            if (deadline.getVehicle() instanceof HibernateProxy proxy) {
                extractedVehicleId = (UUID) proxy.getHibernateLazyInitializer().getIdentifier();
            } else {
                extractedVehicleId = deadline.getVehicle().getId();
            }
        }

        return new DeadlineResponse(
                deadline.getId(),
                deadline.getReason(),
                deadline.getDueDate() != null ? deadline.getDueDate().toString() : null,
                extractedVehicleId,
                deadline.getRecurrence() != null ? deadline.getRecurrence().toString() : null,
                deadline.isRecalculatedFromCompletion(),
                deadline.isCompleted(),
                deadline.getCompletionDate() != null ? deadline.getCompletionDate().toString() : null,
                includeNotes ? deadline.getNotes() : null,
                deadline.isExpired(today));
    }

    public static DeadlineResponse fromEntity(Deadline deadline, LocalDate today) {
        return fromEntity(deadline, true, today);
    }
}