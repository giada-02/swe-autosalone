package com.autosalone.application.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.inputs.QuotationUpdateInput;
import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringCatalogItems;
import com.autosalone.application.ports.driven.ForStoringContracts;
import com.autosalone.application.ports.driven.ForStoringCustomers;
import com.autosalone.application.ports.driven.ForStoringQuotations;
import com.autosalone.application.ports.driven.ForStoringVehicles;
import com.autosalone.application.ports.driving.quotation.ForExpiringQuotations;
import com.autosalone.application.ports.driving.quotation.ForGettingQuotations;
import com.autosalone.application.ports.driving.quotation.ForManagingQuotationItems;
import com.autosalone.application.ports.driving.quotation.ForManagingQuotations;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.models.Vehicle;
import com.autosalone.domain.models.catalog.AppliedItem;
import com.autosalone.domain.models.catalog.PurchasableItem;
import com.autosalone.domain.models.discounts.DiscountStrategy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class QuotationService
        implements ForGettingQuotations, ForManagingQuotations, ForManagingQuotationItems, ForExpiringQuotations {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringQuotations quotationRepository;

    @Inject
    private ForStoringContracts contractRepository;

    @Inject
    private ForStoringVehicles vehicleRepository;

    @Inject
    private ForStoringCustomers customerRepository;

    @Inject
    private ForStoringCatalogItems catalogRepository;

    // read

    @Override
    public Quotation getQuotationById(UUID id) {
        return quotationRepository.getQuotationById(id);
    }

    @Override
    public List<Quotation> getQuotations(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived, UUID vehicleId,
            UUID customerId, List<QuotationStatus> statusList) {
        LocalDate today = timeProvider.today();
        return quotationRepository.findQuotations(dateFrom, dateTo, isArchived, vehicleId, customerId, statusList,
                today);
    }

    // write

    @Override
    @Transactional
    public Quotation addQuotation(UUID vehicleId, UUID customerId) {
        LocalDate today = timeProvider.today();
        Vehicle vehicle = vehicleRepository.getVehicleById(vehicleId);
        Customer customer = customerRepository.getCustomerById(customerId);

        Quotation quotation = new Quotation(vehicle, customer, today);

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation cloneQuotation(UUID quotationId) {
        LocalDate today = timeProvider.today();
        Quotation quotation = getQuotationById(quotationId);

        Quotation clonedQuotation = new Quotation(quotation, today);

        quotationRepository.save(clonedQuotation);
        return clonedQuotation;
    }

    @Override
    @Transactional
    public Quotation issueQuotation(UUID quotationId) {
        LocalDate today = timeProvider.today();
        Quotation quotation = getQuotationById(quotationId);

        quotation.issue(today);

        Vehicle vehicle = quotation.getVehicle();
        if (vehicle.getStatus() == VehicleStatus.AVAILABLE) {
            vehicle.setStatus(VehicleStatus.QUOTED);
            vehicleRepository.save(vehicle);
        }

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation archiveQuotation(UUID quotationId) {
        LocalDate today = timeProvider.today();
        Quotation quotation = getQuotationById(quotationId);

        quotation.archive(today);

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation unarchiveQuotation(UUID quotationId) {
        Quotation quotation = getQuotationById(quotationId);

        quotation.unarchive();

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation updateQuotation(UUID quotationId, QuotationUpdateInput input) {
        Quotation quotation = getQuotationById(quotationId);

        quotation.updateExpiration(input.expirationPolicy(), input.expirationDate());
        quotation.setDate(input.date());
        quotation.setAdditionalFees(input.additionalFees());
        quotation.setPublicNotes(input.publicNotes());
        quotation.setInternalNotes(input.internalNotes());
        quotation.setVehicleSellingPriceSnapshot(input.vehicleSellingPrice());

        if (!quotation.getVehicle().getId().equals(input.vehicleId())) {
            Vehicle vehicle = vehicleRepository.getVehicleById(input.vehicleId());
            quotation.setVehicle(vehicle);
        }

        if (!quotation.getCustomer().getId().equals(input.customerId())) {
            Customer customer = customerRepository.getCustomerById(input.customerId());
            quotation.setCustomer(customer);
        }

        if (input.discountType() != null) {
            DiscountStrategy newStrategy = input.discountType().createStrategy(input.discountValue());
            quotation.setDiscountStrategy(newStrategy);
        } else {
            quotation.setDiscountStrategy(null);
        }

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public QuotationCleanupResult expireOutdatedQuotations() {
        LocalDate today = timeProvider.today();
        List<Quotation> expiredQuotations = quotationRepository.findExpiredQuotations(today);

        Set<Vehicle> affectedVehicles = new HashSet<>();
        int voidedContractsCount = 0;
        int freedVehiclesCount = 0;

        for (Quotation quotation : expiredQuotations) {
            quotation.expire();
            quotationRepository.save(quotation);

            List<Contract> linkedDrafts = contractRepository.findDraftContractsBySourceQuotation(quotation.getId());
            for (Contract draftContract : linkedDrafts) {
                draftContract.voidDocument();
                contractRepository.save(draftContract);
                voidedContractsCount++;
            }

            affectedVehicles.add(quotation.getVehicle());
        }

        for (Vehicle vehicle : affectedVehicles) {
            if (vehicle.getStatus() == VehicleStatus.QUOTED
                    && !quotationRepository.existsIssuedQuotationForVehicle(vehicle.getId())) {
                vehicle.setStatus(VehicleStatus.AVAILABLE);
                vehicleRepository.save(vehicle);
                freedVehiclesCount++;
            }
        }

        return new QuotationCleanupResult(
                expiredQuotations.size(),
                voidedContractsCount,
                freedVehiclesCount);
    }

    // items

    @Override
    @Transactional
    public Quotation addItemsToQuotation(UUID quotationId, Set<UUID> catalogItemIds) {
        Quotation quotation = getQuotationById(quotationId);

        if (catalogItemIds == null || catalogItemIds.isEmpty())
            return quotation;

        for (UUID itemId : catalogItemIds) {
            PurchasableItem item = catalogRepository.getItemById(itemId);
            AppliedItem appliedItem = new AppliedItem(item);
            quotation.addItem(appliedItem);
        }

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation updateAppliedItemPrice(UUID quotationId, UUID catalogItemId, BigDecimal newPrice) {
        Quotation quotation = getQuotationById(quotationId);

        AppliedItem targetItem = quotation.getItems().stream()
                .filter(applied -> Objects.equals(applied.getItem().getId(), catalogItemId))
                .findFirst()
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Accessory of id: " + catalogItemId + " not found in this quotation of id: "
                                        + quotationId));

        quotation.setAppliedItemPrice(targetItem, newPrice);

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation removeItemsFromQuotation(UUID quotationId, Set<UUID> catalogItemIds) {
        Quotation quotation = getQuotationById(quotationId);

        if (catalogItemIds == null || catalogItemIds.isEmpty())
            return quotation;

        List<AppliedItem> itemsToRemove = quotation.getItems().stream()
                .filter(applied -> catalogItemIds.contains(applied.getItem().getId()))
                .toList();

        for (AppliedItem item : itemsToRemove) {
            quotation.removeItem(item);
        }

        quotationRepository.save(quotation);
        return quotation;
    }
}
