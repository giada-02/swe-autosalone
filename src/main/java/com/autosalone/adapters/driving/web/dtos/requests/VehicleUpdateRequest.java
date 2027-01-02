package com.autosalone.adapters.driving.web.dtos.requests;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.autosalone.application.inputs.VehicleUpdateInput;
import com.autosalone.domain.enums.VehicleCondition;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record VehicleUpdateRequest(
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String brand,
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String model,
        @NotBlank @Size(max = 255, message = "cannot exceed 255 characters") String color,
        @NotNull VehicleCondition condition,
        @PositiveOrZero BigDecimal sellingPrice,
        LocalDate handoverDate,
        @Size(max = 20, message = "cannot exceed 20 characters") String licensePlate,
        LocalDate registrationDate,
        @PositiveOrZero Double kilometers,
        @NotNull boolean inShowroom) {

    public VehicleUpdateInput toVehicleUpdateInput() {
        return new VehicleUpdateInput(
                this.brand,
                this.model,
                this.color,
                this.condition,
                this.sellingPrice,
                this.handoverDate,
                this.licensePlate,
                this.registrationDate,
                this.kilometers,
                this.inShowroom);
    }
}