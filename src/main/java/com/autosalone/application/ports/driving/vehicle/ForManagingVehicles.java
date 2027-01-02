package com.autosalone.application.ports.driving.vehicle;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.VehicleCreateInput;
import com.autosalone.application.inputs.VehicleUpdateInput;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.Vehicle;

public interface ForManagingVehicles {

    public Vehicle addVehicle(VehicleCreateInput input);

    public Vehicle addPurchaseTransaction(UUID vehicleId, BigDecimal amount, LocalDate date);

    public Vehicle withdrawVehicle(UUID vehicleId, String reason, LocalDate today);

    public Transaction addExpense(UUID vehicleId, String description, BigDecimal amount, LocalDate date);

    public Vehicle updateVehicle(UUID vehicleId, VehicleUpdateInput input);
}