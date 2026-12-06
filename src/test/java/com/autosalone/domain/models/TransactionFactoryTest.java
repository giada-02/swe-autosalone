package com.autosalone.domain.models;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.autosalone.domain.enums.VehicleCondition;

public class TransactionFactoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Test
    public void createVehiclePurchase_ForVehicleWithPurchaseTransactionAlready_ThrowsException() {
        Vehicle car = new Vehicle.VehicleBuilder()
                .setBrand("Fiat")
                .setModel("Panda")
                .setColor("Rosso")
                .setIsInShowroom(true)
                .setSellingPrice(new BigDecimal("20000"))
                .setCondition(VehicleCondition.SECONDHAND)
                .build();
        Transaction purchaseTransaction = TransactionFactory.createVehiclePurchase(car, new BigDecimal("9000"), TODAY);
        car.setPurchaseTransaction(purchaseTransaction);

        assertNotNull(car.getPurchaseTransaction());
        assertThrows(IllegalStateException.class,
                () -> TransactionFactory.createVehiclePurchase(car, new BigDecimal("8000"), TODAY));
    }
}
