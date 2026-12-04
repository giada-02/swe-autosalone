package com.autosalone.application.outputs;

public record QuotationCleanupResult(
        int expiredQuotations,
        int voidedContracts,
        int freedVehicles) {
}