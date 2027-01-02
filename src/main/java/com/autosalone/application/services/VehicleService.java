package com.autosalone.application.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.inputs.DeadlineInput;
import com.autosalone.application.inputs.VehicleCreateInput;
import com.autosalone.application.inputs.VehicleUpdateInput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringContracts;
import com.autosalone.application.ports.driven.ForStoringDeadlines;
import com.autosalone.application.ports.driven.ForStoringQuotations;
import com.autosalone.application.ports.driven.ForStoringTransactions;
import com.autosalone.application.ports.driven.ForStoringVehicles;
import com.autosalone.application.ports.driving.vehicle.ForGettingVehicles;
import com.autosalone.application.ports.driving.vehicle.ForManagingVehicleDeadlines;
import com.autosalone.application.ports.driving.vehicle.ForManagingVehicles;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Deadline;
import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.TransactionFactory;
import com.autosalone.domain.models.Vehicle;
import com.autosalone.utils.Utils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class VehicleService implements ForGettingVehicles, ForManagingVehicles, ForManagingVehicleDeadlines {

    @Inject
    private ForGettingCurrentTime timeProvider;

    @Inject
    private ForStoringVehicles vehicleRepository;

    @Inject
    private ForStoringDeadlines deadlineRepository;

    @Inject
    private ForStoringTransactions transactionRepository;

    @Inject
    private ForStoringQuotations quotationRepository;

    @Inject
    private ForStoringContracts contractRepository;

    // read

    @Override
    public Vehicle getVehicleById(UUID id) {
        return vehicleRepository.getVehicleById(id);
    }

    @Override
    public List<Vehicle> getVehiclesForOwner(String keyword, String brand, VehicleCondition condition,
            BigDecimal maxPrice, Boolean isInShowroom, List<VehicleStatus> statusList) {

        String sanitizedKeyword = Utils.sanitizeLikeKeyword(keyword);
        return vehicleRepository.findVehicles(sanitizedKeyword, brand, condition, maxPrice, isInShowroom, statusList);
    }

    @Override
    public List<Vehicle> getVehiclesForCustomer(UUID customerId) {
        List<Contract> customerContracts = contractRepository.findContracts(
                null, null, null, null, customerId,
                List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED));

        return customerContracts.stream().map(Contract::getVehicle).distinct().toList();
    }

    @Override
    public List<String> getAllBrands() {
        return vehicleRepository.findAllBrands();
    }

    @Override
    public boolean isVehicleAssignedToCustomer(UUID vehicleId, UUID customerId) {
        return hasContractForVehicle(vehicleId, customerId,
                List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED));
    }

    @Override
    public boolean isVehicleSoldToCustomer(UUID vehicleId, UUID customerId) {
        return hasContractForVehicle(vehicleId, customerId, List.of(ContractStatus.COMPLETED));
    }

    private boolean hasContractForVehicle(UUID vehicleId, UUID customerId, List<ContractStatus> statuses) {
        return !contractRepository.findContracts(null, null, null, vehicleId, customerId, statuses).isEmpty();
    }

    // write

    @Override
    @Transactional
    public Vehicle addVehicle(VehicleCreateInput input) {

        Vehicle vehicle = new Vehicle.VehicleBuilder()
                .setBrand(input.brand())
                .setModel(input.model())
                .setColor(input.color())
                .setCondition(input.condition())
                .setSellingPrice(input.sellingPrice())
                .setHandoverDate(input.handoverDate())
                .setLicensePlate(input.licensePlate())
                .setRegistrationDate(input.registrationDate())
                .setKilometers(input.kilometers())
                .setIsInShowroom(input.inShowroom())
                .build();

        if (input.purchaseTransactionAmount() != null || input.purchaseTransactionDate() != null) {
            Transaction purchase = TransactionFactory.createVehiclePurchase(vehicle,
                    input.purchaseTransactionAmount(), input.purchaseTransactionDate());
            vehicle.setPurchaseTransaction(purchase);
        }

        vehicleRepository.save(vehicle);
        return vehicle;
    }

    @Override
    @Transactional
    public Vehicle addPurchaseTransaction(UUID vehicleId, BigDecimal amount, LocalDate date) {
        Vehicle vehicle = getVehicleById(vehicleId);

        if (vehicle.getPurchaseTransaction() != null)
            throw new IllegalStateException("A purchase transaction already exists for this vehicle");

        Transaction purchase = TransactionFactory.createVehiclePurchase(vehicle, amount, date);
        vehicle.setPurchaseTransaction(purchase);

        vehicleRepository.save(vehicle);
        return vehicle;
    }

    @Override
    @Transactional
    public Vehicle withdrawVehicle(UUID vehicleId, String reason) {
        LocalDate today = timeProvider.today();
        Vehicle vehicle = getVehicleById(vehicleId);

        vehicle.withdraw(reason);

        vehicleRepository.save(vehicle);

        List<Quotation> openQuotations = quotationRepository.findOpenQuotationsByVehicle(vehicleId, null);

        for (Quotation quotation : openQuotations) {
            quotation.voidDocument(today);
            quotationRepository.save(quotation);
        }

        List<Contract> activeContracts = contractRepository.findContracts(
                null, null, null, vehicleId, null, List.of(
                        ContractStatus.DRAFT,
                        ContractStatus.CONFIRMED));

        for (Contract contract : activeContracts) {
            if (contract.getStatus() == ContractStatus.DRAFT) {
                contract.voidDocument();
            } else {
                contract.cancel(reason);
            }
            contractRepository.save(contract);
        }

        List<Deadline> pendingDeadlines = deadlineRepository.findPendingByVehicleId(vehicleId);
        for (Deadline deadline : pendingDeadlines) {
            deadlineRepository.delete(deadline);
        }

        return vehicle;
    }

    @Override
    @Transactional
    public Transaction addExpense(UUID vehicleId, String description, BigDecimal amount, LocalDate date) {
        Vehicle vehicle = getVehicleById(vehicleId);
        Transaction expense = TransactionFactory.createVehicleExpense(vehicle, description, amount, date);
        vehicle.addExpense(expense);

        transactionRepository.save(expense);
        return expense;
    }

    @Override
    @Transactional
    public Deadline generateStandardInspection(UUID vehicleId, LocalDate lastInspection) {
        LocalDate today = timeProvider.today();
        Vehicle vehicle = getVehicleById(vehicleId);
        Deadline inspectionDeadline = lastInspection != null
                ? vehicle.generateInspectionFromLastDate(lastInspection)
                : vehicle.generateStandardInspectionDeadline(today);

        deadlineRepository.save(inspectionDeadline);
        return inspectionDeadline;
    }

    @Override
    @Transactional
    public Deadline addDeadline(UUID vehicleId, DeadlineInput input) {
        Vehicle vehicle = getVehicleById(vehicleId);

        Deadline deadline = vehicle.addDeadline(input.reason(), input.dueDate(), input.recurrence(),
                input.recalculateFromCompletion());

        deadlineRepository.save(deadline);
        return deadline;
    }

    @Override
    @Transactional
    public Vehicle updateVehicle(UUID vehicleId, VehicleUpdateInput input) {
        Vehicle vehicle = getVehicleById(vehicleId);

        vehicle.setBrand(input.brand());
        vehicle.setModel(input.model());
        vehicle.setColor(input.color());
        vehicle.setCondition(input.condition());
        vehicle.setSellingPrice(input.sellingPrice());
        vehicle.setHandoverDate(input.handoverDate());
        vehicle.setLicensePlate(input.licensePlate());
        vehicle.setRegistrationDate(input.registrationDate());
        vehicle.setKilometers(input.kilometers());
        vehicle.setIsInShowroom(input.inShowroom());

        vehicleRepository.save(vehicle);
        return vehicle;
    }
}