package com.autosalone.application.inputs;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.domain.enums.DiscountType;

public record ContractUpdateInput(
        LocalDate estimatedHandoverDate,
        LocalDate date,
        UUID vehicleId,
        UUID customerId,
        BigDecimal additionalFees,
        String publicNotes,
        String internalNotes,
        BigDecimal vehicleSellingPrice,
        DiscountType discountType,
        BigDecimal discountValue) {
}