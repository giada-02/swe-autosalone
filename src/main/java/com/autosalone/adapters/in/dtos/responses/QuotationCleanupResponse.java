package com.autosalone.adapters.in.dtos.responses;

public record QuotationCleanupResponse(
        int expiredQuotations,
        int voidedContracts,
        int freedVehicles
) {}
