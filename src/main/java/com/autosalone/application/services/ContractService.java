package com.autosalone.application.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.inputs.ContractUpdateInput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringCatalogItems;
import com.autosalone.application.ports.driven.ForStoringContracts;
import com.autosalone.application.ports.driven.ForStoringCustomers;
import com.autosalone.application.ports.driven.ForStoringQuotations;
import com.autosalone.application.ports.driven.ForStoringTransactions;
import com.autosalone.application.ports.driven.ForStoringVehicles;
import com.autosalone.application.ports.driving.contract.ForGettingContracts;
import com.autosalone.application.ports.driving.contract.ForManagingContractItems;
import com.autosalone.application.ports.driving.contract.ForManagingContractTransactions;
import com.autosalone.application.ports.driving.contract.ForManagingContracts;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.TransactionFactory;
import com.autosalone.domain.models.Vehicle;
import com.autosalone.domain.models.catalog.AppliedItem;
import com.autosalone.domain.models.catalog.PurchasableItem;
import com.autosalone.domain.models.discounts.DiscountStrategy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ContractService implements ForGettingContracts, ForManagingContracts,
        ForManagingContractTransactions, ForManagingContractItems {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringContracts contractRepository;

    @Inject
    private ForStoringTransactions transactionRepository;

    @Inject
    private ForStoringQuotations quotationRepository;

    @Inject
    private ForStoringVehicles vehicleRepository;

    @Inject
    private ForStoringCustomers customerRepository;

    @Inject
    private ForStoringCatalogItems catalogRepository;

    // read

    @Override
    public Contract getContractById(UUID id) {
        return contractRepository.getContractById(id);
    }

    @Override
    public List<Contract> getContracts(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived,
            UUID vehicleId, UUID customerId, List<ContractStatus> statusList) {
        return contractRepository.findContracts(dateFrom, dateTo, isArchived, vehicleId, customerId, statusList);
    }

    // write

    @Override
    @Transactional
    public Contract addContract(UUID vehicleId, UUID customerId) {
        LocalDate today = timeProvider.today();
        Vehicle vehicle = vehicleRepository.getVehicleById(vehicleId);
        Customer customer = customerRepository.getCustomerById(customerId);

        Contract contract = new Contract(vehicle, customer, today);

        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract createContractFromQuotation(UUID quotationId) {
        LocalDate today = timeProvider.today();
        Quotation quotation = quotationRepository.getQuotationById(quotationId);

        List<Contract> existingDrafts = contractRepository.findDraftContractsBySourceQuotation(quotationId);
        if (!existingDrafts.isEmpty()) {
            throw new IllegalStateException("A draft contract already exists for this quotation");
        }

        Contract contract = new Contract(quotation, today);

        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract confirmContract(UUID contractId, BigDecimal depositAmount, LocalDate depositDate) {
        LocalDate today = timeProvider.today();
        Contract contract = getContractById(contractId);

        Transaction deposit = null;
        if (depositAmount != null)
            deposit = TransactionFactory.createContractDeposit(contract, depositAmount, depositDate);

        contract.confirm(deposit);

        Quotation quotation = contract.getQuotationReference();
        if (quotation != null) {
            quotation.accept(today);
            quotationRepository.save(quotation);
        }

        Vehicle vehicle = contract.getVehicle();
        vehicle.setStatus(VehicleStatus.RESERVED);
        vehicleRepository.save(vehicle);

        UUID quotationIdToExclude = quotation != null ? quotation.getId() : null;
        List<Quotation> quotations = quotationRepository
                .findOpenQuotationsByVehicle(vehicle.getId(), quotationIdToExclude);
        List<Contract> contracts = contractRepository.findDraftContractsByVehicle(vehicle.getId(),
                contractId);

        for (Quotation q : quotations) {
            q.voidDocument(today);
            quotationRepository.save(q);
        }

        for (Contract c : contracts) {
            c.voidDocument();
            contractRepository.save(c);
        }

        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract completeContract(UUID contractId) {
        LocalDate today = timeProvider.today();
        Contract contract = getContractById(contractId);

        contract.complete();

        Vehicle vehicle = contract.getVehicle();
        if (vehicle.getCondition() == VehicleCondition.NEW)
            vehicle.generateStandardInspectionDeadline(today);
        vehicle.setStatus(VehicleStatus.SOLD);
        vehicleRepository.save(vehicle);

        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract cancelContract(UUID contractId, String reason) {
        Contract contract = getContractById(contractId);

        contract.cancel(reason);

        Vehicle vehicle = contract.getVehicle();
        vehicle.setStatus(VehicleStatus.AVAILABLE);
        vehicleRepository.save(vehicle);

        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract archiveContract(UUID contractId) {
        LocalDate today = timeProvider.today();
        Contract contract = getContractById(contractId);
        contract.archive(today);
        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract unarchiveContract(UUID contractId) {
        Contract contract = getContractById(contractId);
        contract.unarchive();
        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract updateContract(UUID contractId, ContractUpdateInput input) {
        Contract contract = getContractById(contractId);

        contract.setEstimatedHandoverDate(input.estimatedHandoverDate());
        contract.setDate(input.date());
        contract.setAdditionalFees(input.additionalFees());
        contract.setPublicNotes(input.publicNotes());
        contract.setInternalNotes(input.internalNotes());
        contract.setVehicleSellingPriceSnapshot(input.vehicleSellingPrice());

        if (!contract.getVehicle().getId().equals(input.vehicleId())) {
            Vehicle vehicle = vehicleRepository.getVehicleById(input.vehicleId());
            contract.setVehicle(vehicle);
        }

        if (!contract.getCustomer().getId().equals(input.customerId())) {
            Customer customer = customerRepository.getCustomerById(input.customerId());
            contract.setCustomer(customer);
        }

        if (input.discountType() != null) {
            DiscountStrategy newStrategy = input.discountType().createStrategy(input.discountValue());
            contract.setDiscountStrategy(newStrategy);
        } else {
            contract.setDiscountStrategy(null);
        }

        contractRepository.save(contract);
        return contract;
    }

    // payments

    @Override
    @Transactional
    public Transaction addPaymentToContract(UUID contractId, String paymentDescription,
            BigDecimal paymentAmount, LocalDate paymentDate) {
        Contract contract = getContractById(contractId);

        Transaction payment = TransactionFactory.createContractPayment(contract, paymentDescription, paymentAmount,
                paymentDate);
        contract.registerPayment(payment);

        transactionRepository.save(payment);
        return payment;
    }

    @Override
    @Transactional
    public Transaction addRefundToContract(UUID contractId, String refundDescription, BigDecimal refundAmount,
            LocalDate refundDate) {
        Contract contract = getContractById(contractId);

        Transaction refund = TransactionFactory.createContractRefund(contract, refundDescription, refundAmount,
                refundDate);
        contract.registerRefund(refund);

        transactionRepository.save(refund);
        return refund;
    }

    // items

    @Override
    @Transactional
    public Contract addItemsToContract(UUID contractId, Set<UUID> catalogItemIds) {
        Contract contract = getContractById(contractId);

        if (catalogItemIds == null || catalogItemIds.isEmpty())
            return contract;

        for (UUID itemId : catalogItemIds) {
            PurchasableItem item = catalogRepository.getItemById(itemId);
            AppliedItem appliedItem = new AppliedItem(item);
            contract.addItem(appliedItem);
        }

        contractRepository.save(contract);
        return contract;

    }

    @Override
    @Transactional
    public Contract updateAppliedItemPrice(UUID contractId, UUID catalogItemId, BigDecimal newPrice) {
        Contract contract = getContractById(contractId);

        AppliedItem targetItem = contract.getItems().stream()
                .filter(applied -> applied.getItem().getId().equals(catalogItemId))
                .findFirst()
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Accessory of id: " + catalogItemId + " not found in this contract of id: "
                                        + contractId));

        contract.setAppliedItemPrice(targetItem, newPrice);

        contractRepository.save(contract);
        return contract;
    }

    @Override
    @Transactional
    public Contract removeItemsFromContract(UUID contractId, Set<UUID> catalogItemIds) {
        Contract contract = getContractById(contractId);

        if (catalogItemIds == null || catalogItemIds.isEmpty())
            return contract;

        List<AppliedItem> itemsToRemove = contract.getItems().stream()
                .filter(applied -> catalogItemIds.contains(applied.getItem().getId()))
                .toList();

        for (AppliedItem item : itemsToRemove) {
            contract.removeItem(item);
        }

        contractRepository.save(contract);
        return contract;
    }
}