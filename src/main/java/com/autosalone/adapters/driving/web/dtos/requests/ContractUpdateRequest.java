package com.autosalone.adapters.driving.web.dtos.requests;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.ContractUpdateInput;
import com.autosalone.domain.enums.DiscountType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ContractUpdateRequest(
        @NotNull LocalDate estimatedHandoverDate,
        @NotNull LocalDate date,
        @NotNull UUID vehicleId,
        @NotNull UUID customerId,
        @PositiveOrZero BigDecimal additionalFees,
        @Size(max = 1000, message = "cannot exceed 1000 characters") String publicNotes,
        @Size(max = 1000, message = "cannot exceed 1000 characters") String internalNotes,
        @PositiveOrZero BigDecimal vehicleSellingPrice,
        DiscountType discountType,
        @PositiveOrZero BigDecimal discountValue) {

    public ContractUpdateRequest {
        if (discountType == null && discountValue != null) {
            throw new IllegalArgumentException(
                    "Cannot apply a discount value without specifying a discount type.");
        }

        if (discountType != null && discountType != DiscountType.NONE && discountValue == null) {
            throw new IllegalArgumentException(
                    "A discount type was specified, but the discount value is missing.");
        }
    }

    public ContractUpdateInput toInput() {
        return new ContractUpdateInput(
                this.estimatedHandoverDate,
                this.date,
                this.vehicleId,
                this.customerId,
                this.additionalFees,
                this.publicNotes,
                this.internalNotes,
                this.vehicleSellingPrice,
                this.discountType,
                this.discountValue);
    }
}