package com.autosalone.adapters.driving.web.dtos.responses;

import java.math.BigDecimal;
import java.util.UUID;

import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;

public record TransactionResponse(
        UUID id,
        String reason,
        BigDecimal amount,
        String date,
        TransactionType type,
        UUID vehicleId,
        UUID contractId) {

    public static TransactionResponse fromEntity(Transaction transaction) {
        if (transaction == null)
            return null;

        UUID vehicleId = transaction.getVehicle() != null ? transaction.getVehicle().getId() : null;
        UUID contractId = transaction.getContract() != null ? transaction.getContract().getId() : null;

        return new TransactionResponse(
                transaction.getId(),
                transaction.getReason(),
                transaction.getAmount(),
                transaction.getDate() != null ? transaction.getDate().toString() : null,
                transaction.getType(),
                vehicleId,
                contractId);
    }
}