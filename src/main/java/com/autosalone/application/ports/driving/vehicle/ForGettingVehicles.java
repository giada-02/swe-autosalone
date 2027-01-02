package com.autosalone.application.ports.driving.vehicle;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Vehicle;

public interface ForGettingVehicles {

    public Vehicle getVehicleById(UUID id);

    public List<Vehicle> getVehiclesForOwner(String keyword, String brand, VehicleCondition condition,
            BigDecimal maxPrice, Boolean isInShowroom, List<VehicleStatus> statusList);

    public List<Vehicle> getVehiclesForCustomer(UUID customerId);

    public List<String> getAllBrands();

    public boolean isVehicleAssignedToCustomer(UUID vehicleId, UUID customerId);

    public boolean isVehicleSoldToCustomer(UUID vehicleId, UUID customerId);
}