package com.autosalone.application.ports.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Vehicle;

public interface ForStoringVehicles {

    public Optional<Vehicle> findById(UUID id);

    public default Vehicle getVehicleById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Vehicle not found of id: " + id));
    }

    public List<Vehicle> findVehicles(String keyword, String brand, VehicleCondition condition, BigDecimal maxPrice,
            Boolean isInShowroom, List<VehicleStatus> statusList);

    public List<Vehicle> findAvailableForSale();

    public List<String> findAllBrands();

    public Vehicle save(Vehicle vehicle);

    public void delete(Vehicle vehicle);
}