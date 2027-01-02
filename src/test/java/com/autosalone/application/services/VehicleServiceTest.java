package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.DeadlineRequest;
import com.autosalone.adapters.driving.web.dtos.requests.PurchaseTransactionRequest;
import com.autosalone.adapters.driving.web.dtos.requests.VehicleCreateRequest;
import com.autosalone.adapters.driving.web.dtos.requests.VehicleUpdateRequest;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringContracts;
import com.autosalone.application.ports.driven.ForStoringDeadlines;
import com.autosalone.application.ports.driven.ForStoringQuotations;
import com.autosalone.application.ports.driven.ForStoringTransactions;
import com.autosalone.application.ports.driven.ForStoringVehicles;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Deadline;
import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.Vehicle;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Mock
    private ForGettingCurrentTime timeProvider;

    @Mock
    private ForStoringVehicles vehicleRepository;

    @Mock
    private ForStoringDeadlines deadlineRepository;

    @Mock
    private ForStoringTransactions transactionRepository;

    @Mock
    private ForStoringQuotations quotationRepository;

    @Mock
    private ForStoringContracts contractRepository;

    @InjectMocks
    private VehicleService vehicleService;

    private UUID vehicleId;
    private Vehicle mockVehicle;

    @BeforeEach
    void setUp() {
        vehicleId = UUID.randomUUID();
        mockVehicle = mock(Vehicle.class);
    }

    // read

    @Test
    void getVehicleById_Success() {
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);
        Vehicle vehicle = vehicleService.getVehicleById(vehicleId);
        assertNotNull(vehicle);
    }

    @Test
    void getVehiclesForOwner_Success() {
        String keyword = "Panda";
        String brand = "Fiat";
        VehicleCondition condition = VehicleCondition.NEW;
        BigDecimal maxPrice = BigDecimal.valueOf(15000);
        Boolean isInShowroom = true;
        List<VehicleStatus> statusList = List.of(VehicleStatus.AVAILABLE);

        when(mockVehicle.getId()).thenReturn(vehicleId);

        when(vehicleRepository.findVehicles(keyword, brand, condition, maxPrice, isInShowroom, statusList))
                .thenReturn(List.of(mockVehicle));

        List<Vehicle> vehicles = vehicleService.getVehiclesForOwner(
                keyword, brand, condition, maxPrice, isInShowroom, statusList);

        assertEquals(1, vehicles.size());
        assertEquals(vehicleId, vehicles.get(0).getId());

        verify(vehicleRepository).findVehicles(keyword, brand, condition, maxPrice, isInShowroom, statusList);
        verifyNoInteractions(contractRepository);
    }

    @Test
    void getVehiclesForCustomer_Success() {
        UUID customerId = UUID.randomUUID();
        Contract mockContract = mock(Contract.class);

        when(contractRepository.findContracts(
                null, null, null, null, customerId,
                List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED)))
                .thenReturn(List.of(mockContract));

        when(mockContract.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getId()).thenReturn(vehicleId);

        List<Vehicle> vehicles = vehicleService.getVehiclesForCustomer(customerId);

        assertEquals(1, vehicles.size());
        assertEquals(vehicleId, vehicles.get(0).getId());

        verify(contractRepository).findContracts(null, null, null, null, customerId,
                List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED));
        verifyNoInteractions(vehicleRepository);
    }

    @Test
    void isVehicleAssignedToCustomer_ReturnsTrue() {
        UUID customerId = UUID.randomUUID();
        Contract mockContract = mock(Contract.class);

        when(contractRepository.findContracts(
                null, null, null, vehicleId, customerId,
                List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED)))
                .thenReturn(List.of(mockContract));

        boolean result = vehicleService.isVehicleAssignedToCustomer(vehicleId, customerId);

        assertTrue(result);
    }

    @Test
    void isVehicleAssignedToCustomer_ReturnsFalse() {
        UUID customerId = UUID.randomUUID();

        when(contractRepository.findContracts(
                null, null, null, vehicleId, customerId,
                List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED)))
                .thenReturn(List.of());

        boolean result = vehicleService.isVehicleAssignedToCustomer(vehicleId, customerId);

        assertFalse(result);
    }

    @Test
    void isVehicleSoldToCustomer_ReturnsTrue() {
        UUID customerId = UUID.randomUUID();
        Contract mockContract = mock(Contract.class);

        when(contractRepository.findContracts(
                null, null, null, vehicleId, customerId, List.of(ContractStatus.COMPLETED)))
                .thenReturn(List.of(mockContract));

        boolean result = vehicleService.isVehicleSoldToCustomer(vehicleId, customerId);

        assertTrue(result);
    }

    @Test
    void isVehicleSoldToCustomer_ReturnsFalse() {
        UUID customerId = UUID.randomUUID();

        when(contractRepository.findContracts(
                null, null, null, vehicleId, customerId, List.of(ContractStatus.COMPLETED)))
                .thenReturn(List.of());

        boolean result = vehicleService.isVehicleSoldToCustomer(vehicleId, customerId);

        assertFalse(result);
    }

    @Test
    void getAllBrands_Success() {
        List<String> mockBrands = List.of("Audi", "BMW", "Fiat");

        when(vehicleRepository.findAllBrands()).thenReturn(mockBrands);

        List<String> brands = vehicleService.getAllBrands();

        assertEquals(3, brands.size());
        assertTrue(brands.contains("BMW"));
        verify(vehicleRepository).findAllBrands();
    }

    // write

    @Test
    void addVehicle_Success_WithPurchaseTransaction() {
        VehicleCreateRequest request = new VehicleCreateRequest("Fiat", "Panda", "Rosso", VehicleCondition.NEW,
                BigDecimal.valueOf(12000), null, "AB123CD", TODAY, 0.0, true,
                new PurchaseTransactionRequest(BigDecimal.valueOf(10000), TODAY));

        Vehicle vehicle = vehicleService.addVehicle(request.toVehicleCreateInput());

        assertNotNull(vehicle);
        assertNotNull(vehicle.getPurchaseTransaction());
        verify(vehicleRepository).save(any(Vehicle.class));
    }

    @Test
    void addVehicle_Success_WithoutPurchaseTransaction() {
        VehicleCreateRequest requestNoPurchase = new VehicleCreateRequest(
                "BMW", "X5", "Nero", VehicleCondition.SECONDHAND, BigDecimal.valueOf(30000), null,
                "ZA999ZZ", TODAY, 50000.0, true, null);

        Vehicle vehicle = vehicleService.addVehicle(requestNoPurchase.toVehicleCreateInput());

        assertNotNull(vehicle);
        assertNull(vehicle.getPurchaseTransaction());
        verify(vehicleRepository).save(any(Vehicle.class));
    }

    @Test
    void withdrawVehicle_Success_VoidsQuotationsCancelsContractsAndRemovesDeadlines() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Quotation mockQuotation = mock(Quotation.class);
        Contract mockDraftContract = mock(Contract.class);
        Contract mockConfirmedContract = mock(Contract.class);

        when(mockDraftContract.getStatus()).thenReturn(ContractStatus.DRAFT);
        when(mockConfirmedContract.getStatus()).thenReturn(ContractStatus.CONFIRMED);

        when(quotationRepository.findOpenQuotationsByVehicle(eq(vehicleId), any()))
                .thenReturn(List.of(mockQuotation));

        when(contractRepository.findContracts(any(), any(), any(), eq(vehicleId), any(), any()))
                .thenReturn(List.of(mockDraftContract, mockConfirmedContract));

        Deadline mockPendingDeadline = mock(Deadline.class);
        when(deadlineRepository.findPendingByVehicleId(vehicleId))
                .thenReturn(List.of(mockPendingDeadline));

        vehicleService.withdrawVehicle(vehicleId, "Danno irreparabile");

        verify(mockVehicle).withdraw("Danno irreparabile");
        verify(vehicleRepository).save(mockVehicle);

        // verifica Preventivi
        verify(mockQuotation).voidDocument(TODAY);
        verify(quotationRepository).save(mockQuotation);

        // verifica Contratti
        verify(mockDraftContract).voidDocument(); // Draft -> Void
        verify(mockConfirmedContract).cancel("Danno irreparabile"); // Confirmed -> Cancel
        verify(contractRepository).save(mockDraftContract);
        verify(contractRepository).save(mockConfirmedContract);

        // verifica Scadenze
        verify(deadlineRepository).findPendingByVehicleId(vehicleId);
        verify(deadlineRepository).delete(mockPendingDeadline);
    }

    @Test
    void addExpense_Success() {
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);
        when(mockVehicle.getBrand()).thenReturn("Audi");
        when(mockVehicle.getModel()).thenReturn("A3");

        Transaction expense = vehicleService.addExpense(vehicleId, "Cambio gomme", BigDecimal.valueOf(400), TODAY);

        assertNotNull(expense);
        verify(mockVehicle).addExpense(any(Transaction.class));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void generateStandardInspection_FromRegistration() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Deadline mockDeadline = mock(Deadline.class);
        when(mockVehicle.generateStandardInspectionDeadline(TODAY)).thenReturn(mockDeadline);

        Deadline deadline = vehicleService.generateStandardInspection(vehicleId, null);

        assertNotNull(deadline);
        verify(mockVehicle).generateStandardInspectionDeadline(TODAY);
        verify(deadlineRepository).save(mockDeadline);
    }

    @Test
    void generateStandardInspection_FromLastInspection() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Deadline mockDeadline = mock(Deadline.class);
        LocalDate lastDate = TODAY.minusYears(2);
        when(mockVehicle.generateInspectionFromLastDate(lastDate)).thenReturn(mockDeadline);

        Deadline deadline = vehicleService.generateStandardInspection(vehicleId, lastDate);

        assertNotNull(deadline);
        verify(mockVehicle).generateInspectionFromLastDate(lastDate);
        verify(deadlineRepository).save(mockDeadline);
    }

    @Test
    void addDeadline_Success() {
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Deadline mockDeadline = mock(Deadline.class);

        DeadlineRequest request = new DeadlineRequest("Bollo", TODAY, Period.ofYears(1), false);

        when(mockVehicle.addDeadline(anyString(), any(LocalDate.class), any(Period.class), anyBoolean()))
                .thenReturn(mockDeadline);

        Deadline deadline = vehicleService.addDeadline(vehicleId, request.toDeadlineInput());

        assertNotNull(deadline);
        verify(mockVehicle).addDeadline(request.reason(), request.dueDate(), request.recurrence(),
                request.recalculateFromCompletion());
        verify(deadlineRepository).save(mockDeadline);
    }

    @Test
    void addPurchaseTransaction_Success() {
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);
        when(mockVehicle.getPurchaseTransaction()).thenReturn(null);

        assertDoesNotThrow(() -> vehicleService.addPurchaseTransaction(vehicleId, BigDecimal.valueOf(10000), TODAY));

        verify(mockVehicle).setPurchaseTransaction(any(Transaction.class));
        verify(vehicleRepository).save(mockVehicle);
    }

    @Test
    void addPurchaseTransaction_AlreadyExists_ThrowsException() {
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Transaction existingTransaction = mock(Transaction.class);
        when(mockVehicle.getPurchaseTransaction()).thenReturn(existingTransaction);

        assertThrows(IllegalStateException.class,
                () -> vehicleService.addPurchaseTransaction(vehicleId, BigDecimal.valueOf(10000), TODAY));

        verify(mockVehicle, never()).setPurchaseTransaction(any());
    }

    @Test
    void updateVehicle_Success_OnlyUpdatesBaseFields() {
        VehicleUpdateRequest request = new VehicleUpdateRequest("Fiat", "Panda", "Rosso", VehicleCondition.NEW,
                BigDecimal.valueOf(12000), null, "AB123CD", TODAY, 0.0, true);

        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        assertDoesNotThrow(() -> vehicleService.updateVehicle(vehicleId, request.toVehicleUpdateInput()));

        verify(mockVehicle).setBrand("Fiat");
        verify(mockVehicle).setSellingPrice(BigDecimal.valueOf(12000));

        verify(mockVehicle, never()).setPurchaseTransaction(any());
        verify(vehicleRepository).save(mockVehicle);
    }
}