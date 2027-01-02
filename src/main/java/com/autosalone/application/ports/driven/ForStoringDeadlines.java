package com.autosalone.application.ports.driven;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.models.Deadline;

public interface ForStoringDeadlines {

    public Optional<Deadline> findById(UUID id);

    public default Deadline getDeadlineById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Deadline not found of id: " + id));
    }

    public List<Deadline> findPendingByVehicleId(UUID vehicleId);

    public List<Deadline> findHistoryByVehicleId(UUID vehicleId);

    public List<Deadline> findUrgentDeadlines(LocalDate upToDate);

    public Deadline save(Deadline deadline);

    public void delete(Deadline deadline);
}