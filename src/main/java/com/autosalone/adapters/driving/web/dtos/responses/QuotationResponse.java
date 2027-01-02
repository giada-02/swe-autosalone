package com.autosalone.adapters.driving.web.dtos.responses;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.enums.DiscountType;
import com.autosalone.domain.enums.ExpirationPolicy;
import com.autosalone.domain.enums.QuotationStatus;

public record QuotationResponse(
        UUID id,
        String date,
        QuotationStatus status,
        VehicleResponse vehicle,
        CustomerResponse customer,
        List<AppliedItemResponse> appliedItems,
        BigDecimal additionalFees,
        boolean isArchived,
        String publicNotes,
        String internalNotes,
        BigDecimal vehicleSellingPriceSnapshot,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal finalPrice,
        String expirationDate,
        ExpirationPolicy expirationPolicy) {

    public static QuotationResponse fromEntity(Quotation quotation, LocalDate today) {
        if (quotation == null)
            return null;

        VehicleResponse vehicleResponse = quotation.getVehicle() != null
                ? VehicleResponse.fromEntity(quotation.getVehicle())
                : null;

        CustomerResponse customerResponse = quotation.getCustomer() != null
                ? CustomerResponse.fromEntity(quotation.getCustomer(), false)
                : null;

        List<AppliedItemResponse> itemsResponse = quotation.getItems() != null
                ? quotation.getItems().stream()
                        .map(AppliedItemResponse::fromEntity)
                        .toList()
                : List.of();

        return new QuotationResponse(
                quotation.getId(),
                quotation.getDate() != null ? quotation.getDate().toString() : null,
                quotation.getStatus(today),
                vehicleResponse,
                customerResponse,
                itemsResponse,
                quotation.getAdditionalFees(),
                quotation.isArchived(),
                quotation.getPublicNotes(),
                quotation.getInternalNotes(),
                quotation.getVehicleSellingPriceSnapshot(),
                quotation.getDiscountType(),
                quotation.getDiscountValue(),
                quotation.getSubtotal(),
                quotation.getDiscountAmount(),
                quotation.getFinalPrice(),
                quotation.getExpirationDate() != null ? quotation.getExpirationDate().toString() : null,
                quotation.getExpirationPolicy());
    }
}
