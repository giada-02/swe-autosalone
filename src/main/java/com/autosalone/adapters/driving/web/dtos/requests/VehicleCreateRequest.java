package com.autosalone.adapters.driving.web.dtos.requests;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.autosalone.application.inputs.VehicleCreateInput;
import com.autosalone.domain.enums.VehicleCondition;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record VehicleCreateRequest(
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String brand,
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String model,
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String color,
        @NotNull VehicleCondition condition,
        @PositiveOrZero BigDecimal sellingPrice,
        LocalDate handoverDate,
        @Size(max = 20, message = "cannot exceed 20 characters") String licensePlate,
        LocalDate registrationDate,
        @PositiveOrZero Double kilometers,
        @NotNull boolean inShowroom,
        PurchaseTransactionRequest purchaseTransaction) {

    public VehicleCreateInput toVehicleCreateInput() {
        return new VehicleCreateInput(
                this.brand,
                this.model,
                this.color,
                this.condition,
                this.sellingPrice,
                this.handoverDate,
                this.licensePlate,
                this.registrationDate,
                this.kilometers,
                this.inShowroom,
                this.purchaseTransaction != null ? this.purchaseTransaction.amount() : null,
                this.purchaseTransaction != null ? this.purchaseTransaction.date() : null);
    }
}