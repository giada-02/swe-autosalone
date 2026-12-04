package com.autosalone.application.records;

public record QuotationCleanupResult(
        int expiredQuotations,
        int voidedContracts,
        int freedVehicles) {
}