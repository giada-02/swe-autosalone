package com.autosalone.application.ports.driving.vehicle;

import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.DeadlineInput;
import com.autosalone.domain.models.Deadline;

public interface ForManagingVehicleDeadlines {

    public Deadline generateStandardInspection(UUID vehicleId, LocalDate lastInspection, LocalDate today);

    public Deadline addDeadline(UUID vehicleId, DeadlineInput input);
}