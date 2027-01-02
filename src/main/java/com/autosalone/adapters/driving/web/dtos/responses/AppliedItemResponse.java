package com.autosalone.adapters.driving.web.dtos.responses;

import java.math.BigDecimal;

import com.autosalone.domain.models.catalog.AppliedItem;

public record AppliedItemResponse(
        CatalogAppliedItemResponse item,
        BigDecimal appliedPrice) {

    public static AppliedItemResponse fromEntity(AppliedItem appliedItem) {
        if (appliedItem == null || appliedItem.getItem() == null) {
            return null;
        }

        return new AppliedItemResponse(
                CatalogAppliedItemResponse.fromEntity(appliedItem.getItem()),
                appliedItem.getAppliedPrice());
    }
}