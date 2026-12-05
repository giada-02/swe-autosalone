package com.autosalone.models;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.enums.VehicleCondition;

@Entity
@Table(name = "contracts")
public class Contract extends SalesDocument {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContractStatus status;

    @OneToOne(cascade = { CascadeType.PERSIST, CascadeType.MERGE })
    @JoinColumn(name = "deposit_transaction_id", referencedColumnName = "id")
    private Transaction deposit; // caparra

    @OneToMany(mappedBy = "contract", cascade = { CascadeType.PERSIST, CascadeType.MERGE }, fetch = FetchType.EAGER)
    private List<Transaction> payments = new ArrayList<>(); // acconti

    @ManyToOne(cascade = { CascadeType.PERSIST, CascadeType.MERGE })
    @JoinColumn(name = "source_quotation_id", referencedColumnName = "id")
    private Quotation quotationReference;

    @Column(name = "estimated_handover_date")
    private LocalDate estimatedHandoverDate;

    @Column(name = "cancelation_reason", columnDefinition = "TEXT")
    private String cancelationReason;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    @JoinColumn(name = "customer_snapshot_id")
    private CustomerSnapshot customerSnapshot;

    protected Contract() {
        super();
    }

    public Contract(Vehicle vehicle, Customer customer, LocalDate today) {
        super(vehicle, customer, today);
        this.status = ContractStatus.DRAFT;
    }

    /// Conversion copy constructor: turns a quotation into a contract
    public Contract(Quotation source, LocalDate today) {
        super(source, today);
        if (source.isArchived()) {
            throw new IllegalStateException("Cannot create a contract from an ARCHIVED quotation.");
        }
        QuotationStatus sourceStatus = source.getStatus(today);
        if (sourceStatus != QuotationStatus.ISSUED) {
            throw new IllegalStateException(
                    "A contract can only be created from an ISSUED quotation (Current status: " + sourceStatus + ")");
        }

        this.status = ContractStatus.DRAFT;
        this.quotationReference = source;
    }

    // getters
    public ContractStatus getStatus() {
        return status;
    }

    public Transaction getDeposit() {
        return deposit;
    }

    public List<Transaction> getPayments() {
        return payments;
    }

    public Quotation getQuotationReference() {
        return quotationReference;
    }

    public LocalDate getEstimatedHandoverDate() {
        return estimatedHandoverDate;
    }

    public String getCancelationReason() {
        return cancelationReason;
    }

    public CustomerSnapshot getCustomerSnapshot() {
        return customerSnapshot;
    }

    public BigDecimal getTotalPayment() {
        BigDecimal total = BigDecimal.ZERO;
        if (this.deposit != null) {
            total = total.add(this.deposit.getAmount());
        }
        for (Transaction payment : this.payments) {
            total = payment.getType() == TransactionType.IN
                    ? total.add(payment.getAmount())
                    : total.subtract(payment.getAmount());
        }
        return total;
    }

    public BigDecimal getRemainingBalance() { // prezzo finale - (caparra + acconti)
        return this.getFinalPrice().subtract(getTotalPayment());
    }

    // setters
    @Override
    public void setVehicle(Vehicle vehicle) {
        if (this.quotationReference != null) {
            throw new IllegalStateException(
                    "Cannot change vehicle: this contract is tied to a pre-existing quotation");
        }
        super.setVehicle(vehicle);
    }

    @Override
    public void setCustomer(Customer customer) {
        if (this.quotationReference != null) {
            throw new IllegalStateException(
                    "Cannot change customer: this contract is tied to a pre-existing quotation");
        }
        super.setCustomer(customer);
    }

    public void setEstimatedHandoverDate(LocalDate estimatedHandoverDate) {
        validateEstimatedHandoverDate(estimatedHandoverDate);
        if (Objects.equals(this.estimatedHandoverDate, estimatedHandoverDate))
            return;
        if (!isDraft())
            throw new IllegalStateException(
                    "Cannot edit the estimated handover date for a contract in status " + this.status);
        this.estimatedHandoverDate = estimatedHandoverDate;
    }

    public void confirm(Transaction deposit) {
        if (this.status != ContractStatus.DRAFT) {
            throw new IllegalStateException("Only a DRAFT contract can be confirmed");
        }

        if (this.estimatedHandoverDate == null) {
            throw new IllegalStateException(
                    "The estimated handover date of the contract must be set before confirming");
        }

        if (deposit != null) {
            if (deposit.getType() != TransactionType.IN)
                throw new IllegalArgumentException("Deposit must be an IN transaction");
            BigDecimal contractTotal = this.getFinalPrice();
            if (contractTotal.compareTo(deposit.getAmount()) < 0)
                throw new IllegalArgumentException("The deposit amount (" + deposit.getAmount()
                        + "€) cannot be over the contract total (" + contractTotal + "€)");
        }

        this.getVehicle().validateVehicleStatusForDocument("Cannot confirm the contract");
        if (this.getVehicle().getCondition() == VehicleCondition.SECONDHAND) {
            validateSecondhandVehicle("Cannot confirm the contract");
        }

        if ((this.getCustomer().getFiscalCode() == null && this.getCustomer().getVatNumber() == null)
                || this.getCustomer().getResidenceCity() == null || this.getCustomer().getZipCode() == null) {
            throw new IllegalStateException(
                    "To confirm the contract the customer requires fiscal data and residency details");
        }

        this.customerSnapshot = new CustomerSnapshot(this.getCustomer());

        this.deposit = deposit;
        this.status = ContractStatus.CONFIRMED;
    }

    public void complete() {
        if (this.status != ContractStatus.CONFIRMED) {
            throw new IllegalStateException("Only a CONFIRMED contract can be completed");
        }

        Vehicle v = this.getVehicle();
        if (v.getHandoverDate() == null) {
            throw new IllegalStateException("The actual handover date must be set before completing the contract");
        }

        if (v.getLicensePlate() == null || v.getLicensePlate().trim().isEmpty()) {
            throw new IllegalStateException(
                    "The licence plate of the associated vehicle must be set before completing the contract");
        }

        if (v.getRegistrationDate() == null) {
            throw new IllegalStateException(
                    "The registration date of the associated vehicle must be set before completing the contract");
        }

        if (this.getRemainingBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException(
                    "Cannot complete contract: balance is not zero. Remaining to pay: "
                            + this.getRemainingBalance());
        }

        this.status = ContractStatus.COMPLETED;
    }

    public void cancel(String reason) {
        if (this.status != ContractStatus.CONFIRMED) {
            throw new IllegalStateException("Only a CONFIRMED contract can be canceled");
        }

        this.cancelationReason = requireCancelationReason(reason);
        this.status = ContractStatus.CANCELED;
    }

    public void voidDocument() {
        if (this.status != ContractStatus.DRAFT) {
            throw new IllegalStateException("Only a DRAFT contract can be voided");
        }
        this.status = ContractStatus.VOIDED;
    }

    public void registerPayment(Transaction payment) {
        if (this.status != ContractStatus.CONFIRMED) {
            throw new IllegalStateException("Cannot accept payments for a contract in status " + this.status);
        }
        if (payment.getType() != TransactionType.IN) {
            throw new IllegalArgumentException("Payment must be a transaction of type IN");
        }
        if (payment.getAmount().compareTo(getRemainingBalance()) > 0) {
            throw new IllegalArgumentException(
                    "Payment amount exceeds the remaining balance (" + this.getRemainingBalance() + ")");
        }
        this.payments.add(payment);
    }

    public void registerRefund(Transaction refund) {
        if (this.status != ContractStatus.CONFIRMED && this.status != ContractStatus.CANCELED) {
            throw new IllegalStateException("Cannot process refunds for a contract in status " + this.status);
        }

        if (refund.getType() != TransactionType.OUT) {
            throw new IllegalArgumentException("Refund must be a transaction of type OUT");
        }

        if (refund.getAmount().compareTo(getTotalPayment()) > 0) {
            throw new IllegalArgumentException(
                    "Cannot refund more than the total payment (" + this.getTotalPayment() + ")");
        }

        this.payments.add(refund);
    }

    @Override
    protected void validateIsEditable() {
        if (this.status != ContractStatus.DRAFT)
            throw new IllegalStateException("Cannot edit contract with status " + this.status);
    }

    @Override
    protected void validateIsArchivable(LocalDate today) {
        if (this.status == ContractStatus.CONFIRMED)
            throw new IllegalStateException("Cannot archive a CONFIRMED contract");
    }

    @Override
    protected boolean isDraft() {
        return this.status == ContractStatus.DRAFT;
    }

    // validation and normalization
    private static String requireCancelationReason(String reason) {
        if (reason == null || reason.isBlank())
            throw new IllegalArgumentException("A cancelation reason must be provided");
        return reason.trim();
    }

    private void validateEstimatedHandoverDate(LocalDate estimatedHandoverDate) {
        if (estimatedHandoverDate == null)
            throw new IllegalArgumentException("Estimated handover date is required");
        if (estimatedHandoverDate.isBefore(this.getDate()))
            throw new IllegalArgumentException("The estimated handover date cannot be before the contract date");
    }
}
