package com.autosalone.application.inputs;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.autosalone.domain.enums.VehicleCondition;

public record VehicleCreateInput(
        String brand,
        String model,
        String color,
        VehicleCondition condition,
        BigDecimal sellingPrice,
        LocalDate handoverDate,
        String licensePlate,
        LocalDate registrationDate,
        Double kilometers,
        boolean inShowroom,
        BigDecimal purchaseTransactionAmount,
        LocalDate purchaseTransactionDate) {
}