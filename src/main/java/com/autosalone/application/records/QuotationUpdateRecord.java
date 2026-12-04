package com.autosalone.application.records;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.domain.enums.ExpirationPolicy;
import com.autosalone.enums.DiscountType;

public record QuotationUpdateRecord(
        LocalDate expirationDate,
        ExpirationPolicy expirationPolicy,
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