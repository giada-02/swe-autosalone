package com.autosalone.adapters.driving.web.dtos.responses;

import java.math.BigDecimal;
import java.util.UUID;

import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Vehicle;

public record VehicleResponse(
        UUID id,
        String brand,
        String model,
        String color,
        VehicleCondition condition,
        BigDecimal sellingPrice,
        String handoverDate,
        String licensePlate,
        String registrationDate,
        Double kilometers,
        boolean isInShowroom,
        VehicleStatus status,
        String withdrawalReason,
        TransactionResponse purchaseTransaction) {

    public static VehicleResponse fromEntity(Vehicle vehicle) {
        if (vehicle == null)
            return null;

        TransactionResponse transactionResponse = vehicle.getPurchaseTransaction() != null
                ? TransactionResponse.fromEntity(vehicle.getPurchaseTransaction())
                : null;

        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getColor(),
                vehicle.getCondition(),
                vehicle.getSellingPrice(),
                vehicle.getHandoverDate() != null ? vehicle.getHandoverDate().toString() : null,
                vehicle.getLicensePlate(),
                vehicle.getRegistrationDate() != null ? vehicle.getRegistrationDate().toString() : null,
                vehicle.getKilometers(),
                vehicle.isInShowroom(),
                vehicle.getStatus(),
                vehicle.getWithdrawalReason(),
                transactionResponse);
    }
}