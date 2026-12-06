package com.autosalone.domain.models;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.utils.TextNormalizer;

// static factory method
public class TransactionFactory {
    private TransactionFactory() {
    }

    public static Transaction createVehiclePurchase(Vehicle vehicle, BigDecimal amount, LocalDate date) {
        if (vehicle.getPurchaseTransaction() != null)
            throw new IllegalStateException(
                    "The purchase transaction has already been registered and cannot be overwritten");
        String reason = String.format("Acquisto - %s %s", vehicle.getBrand(), vehicle.getModel());
        return new Transaction(reason, amount, date, TransactionType.OUT);
    }

    public static Transaction createVehicleExpense(Vehicle vehicle, String description, BigDecimal amount,
            LocalDate date) {
        String reason = String.format("Spesa - %s %s", vehicle.getBrand(), vehicle.getModel());
        return new Transaction(getFormattedReason(reason, description), amount, date, TransactionType.OUT, vehicle);
    }

    public static Transaction createContractDeposit(Contract contract, BigDecimal amount, LocalDate date) {
        String reason = String.format("Caparra Contratto %s %s - %s %s", contract.getCustomer().getFirstName(),
                contract.getCustomer().getLastName(), contract.getVehicle().getBrand(),
                contract.getVehicle().getModel());
        return new Transaction(reason, amount, date, TransactionType.IN);
    }

    public static Transaction createContractPayment(Contract contract, String description, BigDecimal amount,
            LocalDate date) {
        String reason = String.format("Pagamento Contratto %s %s - %s %s", contract.getCustomer().getFirstName(),
                contract.getCustomer().getLastName(), contract.getVehicle().getBrand(),
                contract.getVehicle().getModel());
        return new Transaction(getFormattedReason(reason, description), amount, date, TransactionType.IN, contract);
    }

    public static Transaction createContractRefund(Contract contract, String description, BigDecimal amount,
            LocalDate date) {
        String reason = String.format("Rimborso Contratto %s %s - %s %s", contract.getCustomer().getFirstName(),
                contract.getCustomer().getLastName(), contract.getVehicle().getBrand(),
                contract.getVehicle().getModel());
        return new Transaction(getFormattedReason(reason, description), amount, date, TransactionType.OUT, contract);
    }

    public static Transaction createGeneralExpense(String reason, BigDecimal amount, LocalDate date) {
        return new Transaction(reason, amount, date, TransactionType.OUT);
    }

    public static Transaction createGeneralIncome(String reason, BigDecimal amount, LocalDate date) {
        return new Transaction(reason, amount, date, TransactionType.IN);
    }

    private static String getFormattedReason(String reason, String description) {
        String cleanDescription = TextNormalizer.normalize(description);
        if (cleanDescription != null)
            return reason + ": " + cleanDescription;
        return reason;
    }
}