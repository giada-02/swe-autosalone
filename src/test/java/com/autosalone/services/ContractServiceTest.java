package com.autosalone.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.in.dtos.requests.ContractUpdateRequest;
import com.autosalone.adapters.in.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.in.dtos.responses.ContractCustomerResponse;
import com.autosalone.adapters.in.dtos.responses.ContractResponse;
import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.ports.out.ForStoringCatalogItems;
import com.autosalone.application.ports.out.ForStoringContracts;
import com.autosalone.application.ports.out.ForStoringCustomers;
import com.autosalone.application.ports.out.ForStoringQuotations;
import com.autosalone.application.ports.out.ForStoringTransactions;
import com.autosalone.application.ports.out.ForStoringVehicles;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.Vehicle;
import com.autosalone.domain.models.catalog.AppliedItem;
import com.autosalone.domain.models.catalog.PurchasableItem;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForStoringContracts contractRepository;

    @Mock
    private ForStoringTransactions transactionRepository;

    @Mock
    private ForStoringQuotations quotationRepository;

    @Mock
    private ForStoringVehicles vehicleRepository;

    @Mock
    private ForStoringCustomers customerRepository;

    @Mock
    private ForStoringCatalogItems catalogRepository;

    @InjectMocks
    private ContractService contractService;

    private UUID contractId;
    private UUID quotationId;
    private UUID vehicleId;
    private UUID customerId;

    private Vehicle mockVehicle;
    private Customer mockCustomer;
    private Contract mockContract;

    @BeforeEach
    void setUp() {
        contractId = UUID.randomUUID();
        quotationId = UUID.randomUUID();
        vehicleId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        mockVehicle = mock(Vehicle.class);
        mockCustomer = mock(Customer.class);
        mockContract = mock(Contract.class);
    }

    // read

    @Test
    void getContractById_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        Contract result = contractService.getContractById(contractId);
        assertNotNull(result);
        assertEquals(mockContract, result);
    }

    @Test
    void getContractResponseById_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getId()).thenReturn(contractId);

        ContractResponse response = contractService.getContractResponseById(contractId);

        assertNotNull(response);
        assertEquals(contractId, response.id());
    }

    @Test
    void getContractCustomerResponseById_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getId()).thenReturn(contractId);

        ContractCustomerResponse response = contractService.getContractCustomerResponseById(contractId);

        assertNotNull(response);
        assertEquals(contractId, response.id());
    }

    @Test
    void getContractsForOwner_Success() {
        when(contractRepository.findContracts(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(mockContract));

        List<ContractResponse> results = contractService.getContractsForOwner(null, null, null, null, null, null);
        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(contractRepository).findContracts(null, null, null, null, null, null);
    }

    @Test
    void getContractsForCustomer_Success() {
        when(contractRepository.findContracts(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of(mockContract));

        List<ContractCustomerResponse> results = contractService.getContractsForCustomer(null, null, null, null, null,
                null);
        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(contractRepository).findContracts(null, null, null, null, null, null);
    }

    // write

    @Test
    void addContract_Success() {
        SalesDocumentCreateRequest request = new SalesDocumentCreateRequest(vehicleId, customerId);

        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);
        when(mockVehicle.getSellingPrice()).thenReturn(BigDecimal.valueOf(10000));

        ContractResponse response = contractService.addContract(request);
        assertNotNull(response);
        verify(contractRepository).save(any(Contract.class));
    }

    @Test
    void createContractFromQuotation_Success() {
        when(mockVehicle.getSellingPrice()).thenReturn(BigDecimal.valueOf(10000));
        Quotation sourceQuotation = new Quotation(mockVehicle, mockCustomer, TODAY);
        sourceQuotation.updateExpiration(TODAY.plusDays(10));
        sourceQuotation.issue(TODAY);

        when(quotationRepository.getQuotationById(quotationId)).thenReturn(sourceQuotation);

        contractService.createContractFromQuotation(quotationId);

        verify(contractRepository).save(any(Contract.class));
    }

    @Test
    void confirmContract_WithConflictsAndQuotation_Success() {
        Quotation linkedQuotation = mock(Quotation.class);
        Quotation conflictQuotation = mock(Quotation.class);
        Contract conflictContract = mock(Contract.class);

        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getQuotationReference()).thenReturn(linkedQuotation);
        when(mockContract.getVehicle()).thenReturn(mockVehicle);

        when(linkedQuotation.getId()).thenReturn(quotationId);
        when(mockVehicle.getId()).thenReturn(vehicleId);

        when(quotationRepository.findOpenQuotationsByVehicle(vehicleId, quotationId))
                .thenReturn(List.of(conflictQuotation));
        when(contractRepository.findDraftContractsByVehicle(vehicleId, contractId))
                .thenReturn(List.of(conflictContract));

        when(mockContract.getCustomer()).thenReturn(mockCustomer);
        when(mockCustomer.getFirstName()).thenReturn("Mario");
        when(mockCustomer.getLastName()).thenReturn("Rossi");

        contractService.confirmContract(contractId, BigDecimal.TEN, TODAY);

        verify(mockContract).confirm(any());
        verify(linkedQuotation).accept(TODAY);
        verify(quotationRepository).save(linkedQuotation);

        verify(mockVehicle).setStatus(VehicleStatus.RESERVED);
        verify(vehicleRepository).save(mockVehicle);

        verify(conflictQuotation).voidDocument(TODAY);
        verify(quotationRepository).save(conflictQuotation);

        verify(conflictContract).voidDocument();
        verify(contractRepository).save(conflictContract);

        verify(contractRepository).save(mockContract);
    }

    @Test
    void confirmContract_WithoutQuotation_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getQuotationReference()).thenReturn(null);
        when(mockContract.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getId()).thenReturn(vehicleId);

        when(quotationRepository.findOpenQuotationsByVehicle(vehicleId, null))
                .thenReturn(Collections.emptyList());
        when(contractRepository.findDraftContractsByVehicle(vehicleId, contractId))
                .thenReturn(Collections.emptyList());

        contractService.confirmContract(contractId, null, null);

        verify(mockContract).confirm(null);
        verify(quotationRepository, never()).save(any(Quotation.class));
        verify(contractRepository).save(mockContract);
    }

    @Test
    void completeContract_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getCondition()).thenReturn(VehicleCondition.NEW);

        contractService.completeContract(contractId);

        verify(mockContract).complete();
        verify(mockVehicle).generateStandardInspectionDeadline(TODAY);
        verify(mockVehicle).setStatus(VehicleStatus.SOLD);
        assertFalse(mockVehicle.isInShowroom());

        verify(vehicleRepository).save(mockVehicle);
        verify(contractRepository).save(mockContract);
    }

    @Test
    void cancelContract_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getVehicle()).thenReturn(mockVehicle);

        contractService.cancelContract(contractId, "Motivo cancellazione");

        verify(mockContract).cancel("Motivo cancellazione");
        verify(mockVehicle).setStatus(VehicleStatus.AVAILABLE);

        verify(vehicleRepository).save(mockVehicle);
        verify(contractRepository).save(mockContract);
    }

    @Test
    void archiveContract_Success() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        contractService.archiveContract(contractId);

        assertTrue(contract.isArchived());
        verify(contractRepository).save(contract);
    }

    @Test
    void unarchiveContract_Success() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        contractService.unarchiveContract(contractId);

        assertFalse(contract.isArchived());
        verify(contractRepository).save(contract);
    }

    @Test
    void addPaymentToContract_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);

        when(mockContract.getCustomer()).thenReturn(mockCustomer);
        when(mockCustomer.getFirstName()).thenReturn("Mario");
        when(mockCustomer.getLastName()).thenReturn("Rossi");
        when(mockContract.getVehicle()).thenReturn(mockVehicle);

        contractService.addPaymentToContract(contractId, "Bonifico", BigDecimal.TEN, TODAY);

        verify(mockContract).registerPayment(any(Transaction.class));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void addRefundToContract_Success() {
        when(contractRepository.getContractById(contractId)).thenReturn(mockContract);

        when(mockContract.getCustomer()).thenReturn(mockCustomer);
        when(mockCustomer.getFirstName()).thenReturn("Mario");
        when(mockCustomer.getLastName()).thenReturn("Rossi");
        when(mockContract.getVehicle()).thenReturn(mockVehicle);

        contractService.addRefundToContract(contractId, "Rimborso", BigDecimal.TEN, TODAY);

        verify(mockContract).registerRefund(any(Transaction.class));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void addItemsToContract_Success() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);
        when(catalogRepository.getItemById(catalogItemId)).thenReturn(mockItem);

        contractService.addItemsToContract(contractId, Set.of(catalogItemId));

        assertFalse(contract.getItems().isEmpty());
        verify(contractRepository).save(contract);
    }

    @Test
    void addItemsToContract_NullOrEmptySet_DoesNothing() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        contractService.addItemsToContract(contractId, null);
        contractService.addItemsToContract(contractId, Collections.emptySet());

        verify(contractRepository, never()).save(any());
    }

    @Test
    void removeItemsFromContract_Success() {
        Contract contract = getContract();
        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getId()).thenReturn(catalogItemId);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);

        contract.addItem(new AppliedItem(mockItem));
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        contractService.removeItemsFromContract(contractId, Set.of(catalogItemId));

        assertTrue(contract.getItems().isEmpty());
        verify(contractRepository).save(contract);
    }

    @Test
    void removeItemsFromContract_NullOrEmptySet_DoesNothing() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        contractService.removeItemsFromContract(contractId, null);
        contractService.removeItemsFromContract(contractId, Collections.emptySet());

        verify(contractRepository, never()).save(any());
    }

    @Test
    void updateAppliedItemPrice_Success() {
        Contract contract = getContract();
        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getId()).thenReturn(catalogItemId);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);

        contract.addItem(new AppliedItem(mockItem));
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        BigDecimal newPrice = BigDecimal.valueOf(50);
        contractService.updateAppliedItemPrice(contractId, catalogItemId, newPrice);

        assertEquals(newPrice, contract.getItems().get(0).getAppliedPrice());
        verify(contractRepository).save(contract);
    }

    @Test
    void updateAppliedItemPrice_ItemNotFound() {
        Contract contract = getContract();
        UUID wrongCatalogItemId = UUID.randomUUID();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        assertThrows(ResourceNotFoundException.class, () -> {
            contractService.updateAppliedItemPrice(contractId, wrongCatalogItemId, BigDecimal.TEN);
        });

        verify(contractRepository, never()).save(any());
    }

    @Test
    void updateContract_Success_SameVehicleAndCustomer_NoExtraQueries() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(mockCustomer.getId()).thenReturn(customerId);

        ContractUpdateRequest request = new ContractUpdateRequest(
                TODAY.plusDays(10),
                TODAY,
                vehicleId,
                customerId,
                BigDecimal.ZERO,
                "Note pubbliche",
                "Note interne",
                BigDecimal.valueOf(20000),
                null,
                null);

        assertDoesNotThrow(() -> contractService.updateContract(contractId, request));

        assertEquals(TODAY.plusDays(10), contract.getEstimatedHandoverDate());
        assertEquals("Note interne", contract.getInternalNotes());

        verify(vehicleRepository, never()).getVehicleById(any());
        verify(customerRepository, never()).getCustomerById(any());

        verify(contractRepository).save(contract);
    }

    @Test
    void updateContract_Success_DifferentVehicleAndCustomer_WithQueries() {
        Contract contract = getContract();
        when(contractRepository.getContractById(contractId)).thenReturn(contract);

        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(mockCustomer.getId()).thenReturn(customerId);

        UUID newVehicleId = UUID.randomUUID();
        UUID newCustomerId = UUID.randomUUID();
        Vehicle newMockVehicle = mock(Vehicle.class);
        Customer newMockCustomer = mock(Customer.class);

        when(vehicleRepository.getVehicleById(newVehicleId)).thenReturn(newMockVehicle);
        when(customerRepository.getCustomerById(newCustomerId)).thenReturn(newMockCustomer);

        ContractUpdateRequest request = new ContractUpdateRequest(
                TODAY.plusDays(10),
                TODAY,
                newVehicleId,
                newCustomerId,
                BigDecimal.ZERO,
                "Cambio veicolo",
                null,
                BigDecimal.valueOf(25000),
                null,
                null);

        assertDoesNotThrow(() -> contractService.updateContract(contractId, request));

        assertEquals(newMockVehicle, contract.getVehicle());
        assertEquals(newMockCustomer, contract.getCustomer());

        verify(vehicleRepository).getVehicleById(newVehicleId);
        verify(customerRepository).getCustomerById(newCustomerId);

        verify(contractRepository).save(contract);
    }

    // helper
    private Contract getContract() {
        when(mockVehicle.getSellingPrice()).thenReturn(BigDecimal.valueOf(10000));
        return new Contract(mockVehicle, mockCustomer, TODAY);
    }
}