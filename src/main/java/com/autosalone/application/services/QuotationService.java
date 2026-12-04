package com.autosalone.application.services;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.autosalone.application.ports.in.quotation.ForExpiringQuotations;
import com.autosalone.application.ports.in.quotation.ForGettingQuotations;
import com.autosalone.application.ports.in.quotation.ForManagingQuotationItems;
import com.autosalone.application.ports.in.quotation.ForManagingQuotations;
import com.autosalone.application.ports.out.ForStoringQuotations;
import com.autosalone.application.records.QuotationCleanupResult;
import com.autosalone.application.records.QuotationUpdateRecord;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.models.Quotation;
import com.autosalone.enums.VehicleStatus;
import com.autosalone.exceptions.ResourceNotFoundException;
import com.autosalone.models.Contract;
import com.autosalone.models.Customer;
import com.autosalone.models.Vehicle;
import com.autosalone.models.catalog.AppliedItem;
import com.autosalone.models.catalog.PurchasableItem;
import com.autosalone.models.discounts.DiscountStrategy;
import com.autosalone.repositories.ContractRepository;
import com.autosalone.repositories.VehicleRepository;
import com.autosalone.services.CatalogService;
import com.autosalone.services.CustomerService;
import com.autosalone.services.VehicleService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class QuotationService
        implements ForGettingQuotations, ForManagingQuotations, ForManagingQuotationItems, ForExpiringQuotations {

    @Inject
    private ForStoringQuotations quotationRepository;

    @Inject
    private ContractRepository contractRepository;

    @Inject
    private VehicleRepository vehicleRepository;
    @Inject
    private VehicleService vehicleService;

    @Inject
    private CustomerService customerService;

    @Inject
    private CatalogService catalogService;

    @Inject
    private Clock clock;

    // read

    @Override
    public Quotation getQuotationById(UUID id) {
        return quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found of id: " + id));
    }

    @Override
    public List<Quotation> getQuotations(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived, UUID vehicleId,
            UUID customerId, List<QuotationStatus> statusList) {
        LocalDate today = LocalDate.now(clock);
        return quotationRepository.findQuotations(dateFrom, dateTo, isArchived, vehicleId, customerId, statusList,
                today);
    }

    // write

    @Override
    @Transactional
    public Quotation addQuotation(UUID vehicleId, UUID customerId) {
        LocalDate today = LocalDate.now(clock);
        Vehicle vehicle = vehicleService.getVehicleById(vehicleId);
        Customer customer = customerService.getCustomerById(customerId);

        Quotation quotation = new Quotation(vehicle, customer, today);

        quotationRepository.save(quotation);
        return quotation;
    }

    @Override
    @Transactional
    public Quotation cloneQuotation(UUID quotationId) {
        LocalDate today = LocalDate.now(clock);
        Quotation quotation = getQuotationById(quotationId);

        Quotation clonedQuotation = new Quotation(quotation, today);

        quotationRepository.save(clonedQuotation);
        return clonedQuotation;
    }

    @Override
    @Transactional
    public Quotation issueQuotation(UUID quotationId) {
        LocalDate today = LocalDate.now(clock);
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
        LocalDate today = LocalDate.now(clock);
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
    public Quotation updateQuotation(UUID quotationId, QuotationUpdateRecord request) {
        Quotation quotation = getQuotationById(quotationId);

        quotation.updateExpiration(request.expirationPolicy(), request.expirationDate());
        quotation.setDate(request.date());
        quotation.setAdditionalFees(request.additionalFees());
        quotation.setPublicNotes(request.publicNotes());
        quotation.setInternalNotes(request.internalNotes());
        quotation.setVehicleSellingPriceSnapshot(request.vehicleSellingPrice());

        if (!quotation.getVehicle().getId().equals(request.vehicleId())) {
            Vehicle vehicle = vehicleService.getVehicleById(request.vehicleId());
            quotation.setVehicle(vehicle);
        }

        if (!quotation.getCustomer().getId().equals(request.customerId())) {
            Customer customer = customerService.getCustomerById(request.customerId());
            quotation.setCustomer(customer);
        }

        if (request.discountType() != null) {
            DiscountStrategy newStrategy = request.discountType().createStrategy(request.discountValue());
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
        LocalDate today = LocalDate.now(clock);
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
            PurchasableItem item = catalogService.getItemById(itemId);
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
