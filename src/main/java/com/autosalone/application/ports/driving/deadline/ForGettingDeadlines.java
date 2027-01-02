package com.autosalone.application.ports.driving.deadline;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.outputs.DeadlineOutput;
import com.autosalone.domain.models.Deadline;

public interface ForGettingDeadlines {

    public Deadline getDeadlineById(UUID id);

    public List<DeadlineOutput> getDeadlinesByVehicleId(UUID vehicleId, boolean completed, UUID currentUserId,
            boolean isOwner);

    public List<Deadline> getUrgentDeadlines(LocalDate upToDate, LocalDate today);
}