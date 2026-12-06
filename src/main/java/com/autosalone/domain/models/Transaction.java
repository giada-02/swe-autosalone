package com.autosalone.domain.models;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.domain.enums.TransactionType;

@Entity
@Table(name = "transactions")
public class Transaction extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount; // importo

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private TransactionType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_vehicle_id")
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_contract_id")
    private Contract contract;

    protected Transaction() {
    }

    Transaction(String reason, BigDecimal amount, LocalDate date, TransactionType type) {
        this.reason = requireReason(reason);
        this.amount = validateAmount(amount);
        this.date = requireDate(date);
        this.type = requireType(type);
    }

    Transaction(String reason, BigDecimal amount, LocalDate date, TransactionType type, Vehicle vehicle) {
        this(reason, amount, date, type);
        this.vehicle = vehicle;
    }

    Transaction(String reason, BigDecimal amount, LocalDate date, TransactionType type, Contract contract) {
        this(reason, amount, date, type);
        this.contract = contract;
    }

    // getters
    public UUID getId() {
        return id;
    }

    public String getReason() {
        return reason;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public TransactionType getType() {
        return type;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public Contract getContract() {
        return contract;
    }

    // validation and normalization
    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank())
            throw new IllegalArgumentException("Reason is required");
        return reason.trim();
    }

    private static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null)
            throw new IllegalArgumentException("Amount is required");
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("The amount of the transaction must be positive");
        return amount;
    }

    private static LocalDate requireDate(LocalDate date) {
        if (date == null)
            throw new IllegalArgumentException("Date is required");
        return date;
    }

    private static TransactionType requireType(TransactionType type) {
        if (type == null)
            throw new IllegalArgumentException("Type is required");
        return type;
    }
}
