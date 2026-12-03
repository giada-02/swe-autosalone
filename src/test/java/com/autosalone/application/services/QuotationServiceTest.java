package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.out.QuotationRepository;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.models.Quotation;
import com.autosalone.dtos.requests.QuotationUpdateRequest;
import com.autosalone.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.dtos.responses.QuotationCleanupResponse;
import com.autosalone.dtos.responses.QuotationCustomerResponse;
import com.autosalone.dtos.responses.QuotationResponse;
import com.autosalone.domain.enums.ExpirationPolicy;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.enums.VehicleStatus;
import com.autosalone.exceptions.ResourceNotFoundException;
import com.autosalone.models.Contract;
import com.autosalone.models.Customer;
import com.autosalone.models.Vehicle;
import com.autosalone.models.catalog.AppliedItem;
import com.autosalone.models.catalog.PurchasableItem;
import com.autosalone.repositories.ContractRepository;
import com.autosalone.repositories.VehicleRepository;
import com.autosalone.services.CatalogService;
import com.autosalone.services.CustomerService;
import com.autosalone.services.VehicleService;

@ExtendWith(MockitoExtension.class)
class QuotationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private QuotationRepository quotationRepository;

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private VehicleService vehicleService;

    @Mock
    private CustomerService customerService;

    @Mock
    private CatalogService catalogService;

    @InjectMocks
    private QuotationService quotationService;

    private Vehicle mockVehicle;
    private Customer mockCustomer;
    private Quotation quotation;

    private UUID quotationId;
    private UUID vehicleId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        quotationId = UUID.randomUUID();
        vehicleId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        mockVehicle = mock(Vehicle.class);
        mockCustomer = mock(Customer.class);

        quotation = new Quotation(mockVehicle, mockCustomer, TODAY);
    }

    // read

    @Test
    void getQuotationById_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        Quotation result = quotationService.getQuotationById(quotationId);
        assertNotNull(result);
        assertEquals(quotation, result);
    }

    @Test
    void getQuotationById_NotFound() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> {
            quotationService.getQuotationById(quotationId);
        });
    }

    @Test
    void getQuotationResponseById_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        QuotationResponse response = quotationService.getQuotationResponseById(quotationId);
        assertNotNull(response);
    }

    @Test
    void getQuotationResponseById_NotFound() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> {
            quotationService.getQuotationResponseById(quotationId);
        });
    }

    @Test
    void getQuotationCustomerResponseById_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        QuotationCustomerResponse response = quotationService.getQuotationCustomerResponseById(quotationId);
        assertNotNull(response);
    }

    @Test
    void getQuotationCustomerResponseById_NotFound() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> {
            quotationService.getQuotationCustomerResponseById(quotationId);
        });
    }

    @Test
    void getQuotationsForOwner_Success() {
        when(quotationRepository.findQuotations(any(), any(), any(), any(), any(), any(), eq(TODAY)))
                .thenReturn(List.of(quotation));

        List<QuotationResponse> results = quotationService.getQuotationsForOwner(null, null, null, null, null, null);
        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(quotationRepository).findQuotations(null, null, null, null, null, null, TODAY);
    }

    @Test
    void getQuotationsForCustomer_Success() {
        when(quotationRepository.findQuotations(any(), any(), any(), any(), any(), any(), eq(TODAY)))
                .thenReturn(List.of(quotation));

        List<QuotationCustomerResponse> results = quotationService.getQuotationsForCustomer(null, null, null, null,
                null, null);
        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(quotationRepository).findQuotations(null, null, null, null, null, null, TODAY);
    }

    @Test
    void getVisibleQuotationsForCustomer_Success() {
        when(quotationRepository.findVisibleQuotationsByCustomerId(customerId))
                .thenReturn(List.of(quotation));

        List<QuotationResponse> results = quotationService.getVisibleQuotationsForCustomer(customerId);
        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(quotationRepository).findVisibleQuotationsByCustomerId(customerId);
    }

    // write

    @Test
    void addQuotation_Success() {
        SalesDocumentCreateRequest request = new SalesDocumentCreateRequest(vehicleId, customerId);

        when(vehicleService.getVehicleById(vehicleId)).thenReturn(mockVehicle);
        when(customerService.getCustomerById(customerId)).thenReturn(mockCustomer);

        QuotationResponse response = quotationService.addQuotation(request);
        assertNotNull(response);
        verify(quotationRepository).save(any(Quotation.class));
    }

    @Test
    void cloneQuotation_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        when(mockVehicle.getSellingPrice()).thenReturn(new BigDecimal("10000"));

        QuotationResponse response = quotationService.cloneQuotation(quotationId);
        assertNotNull(response);
        verify(quotationRepository).save(any(Quotation.class));
    }

    @Test
    void issueQuotation_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.AVAILABLE);

        quotation.updateExpiration(TODAY.plusDays(10));

        quotationService.issueQuotation(quotationId);

        assertEquals(QuotationStatus.ISSUED, quotation.getStatus(TODAY));
        verify(mockVehicle).setStatus(VehicleStatus.QUOTED);
        verify(vehicleRepository).save(mockVehicle);
        verify(quotationRepository).save(quotation);
    }

    @Test
    void issueQuotationForQuotedVehicle_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.QUOTED);

        quotation.updateExpiration(TODAY.plusDays(10));

        quotationService.issueQuotation(quotationId);

        assertEquals(QuotationStatus.ISSUED, quotation.getStatus(TODAY));
        verify(mockVehicle, never()).setStatus(VehicleStatus.QUOTED);
        verify(vehicleRepository, never()).save(any());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void issueQuotation_WhenExpirationDateMissing_ThrowsException() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        assertThrows(IllegalStateException.class, () -> {
            quotationService.issueQuotation(quotationId);
        });
        verify(quotationRepository, never()).save(any());
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void archiveQuotation_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        quotationService.archiveQuotation(quotationId);

        assertTrue(quotation.isArchived());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void unarchiveQuotation_Success() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        quotation.archive(TODAY);

        quotationService.unarchiveQuotation(quotationId);

        assertFalse(quotation.isArchived());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void expireOutdatedQuotations_Success() {
        Quotation expiredMock = mock(Quotation.class);
        Contract draftContractMock = mock(Contract.class);

        when(expiredMock.getId()).thenReturn(quotationId);
        when(expiredMock.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getId()).thenReturn(vehicleId);

        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(List.of(expiredMock));
        when(contractRepository.findDraftContractsBySourceQuotation(quotationId))
                .thenReturn(List.of(draftContractMock));

        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.QUOTED);
        when(quotationRepository.existsIssuedQuotationForVehicle(vehicleId)).thenReturn(false);

        QuotationCleanupResponse response = quotationService.expireOutdatedQuotations();

        assertNotNull(response);
        assertEquals(1, response.expiredQuotations());
        assertEquals(1, response.voidedContracts());
        assertEquals(1, response.freedVehicles());

        verify(expiredMock).expire();
        verify(quotationRepository).save(expiredMock);
        verify(draftContractMock).voidDocument();
        verify(contractRepository).save(draftContractMock);

        verify(mockVehicle).setStatus(VehicleStatus.AVAILABLE);
        verify(vehicleRepository).save(mockVehicle);
    }

    @Test
    void expireOutdatedQuotations_WithIssuedQuotation_VehicleStatusRemainsQuoted() {
        Quotation expiredMock = mock(Quotation.class);

        when(expiredMock.getId()).thenReturn(quotationId);
        when(expiredMock.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getId()).thenReturn(vehicleId);

        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(List.of(expiredMock));
        when(contractRepository.findDraftContractsBySourceQuotation(quotationId)).thenReturn(Collections.emptyList());

        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.QUOTED);
        when(quotationRepository.existsIssuedQuotationForVehicle(vehicleId)).thenReturn(true);

        QuotationCleanupResponse response = quotationService.expireOutdatedQuotations();

        assertNotNull(response);
        assertEquals(1, response.expiredQuotations());
        assertEquals(0, response.voidedContracts());
        assertEquals(0, response.freedVehicles());

        verify(expiredMock).expire();
        verify(quotationRepository).save(expiredMock);

        verify(mockVehicle, never()).setStatus(VehicleStatus.AVAILABLE);
        verify(vehicleRepository, never()).save(mockVehicle);
    }

    @Test
    void expireOutdatedQuotations_WhenVehicleNotQuoted_VehicleIsNotFreed() {
        Quotation expiredMock = mock(Quotation.class);

        when(expiredMock.getId()).thenReturn(quotationId);
        when(expiredMock.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.RESERVED);

        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(List.of(expiredMock));
        when(contractRepository.findDraftContractsBySourceQuotation(quotationId)).thenReturn(Collections.emptyList());

        QuotationCleanupResponse response = quotationService.expireOutdatedQuotations();

        assertNotNull(response);
        assertEquals(1, response.expiredQuotations());
        assertEquals(0, response.voidedContracts());
        assertEquals(0, response.freedVehicles());

        verify(expiredMock).expire();
        verify(quotationRepository).save(expiredMock);

        verify(quotationRepository, never()).existsIssuedQuotationForVehicle(any());
        verify(mockVehicle, never()).setStatus(VehicleStatus.AVAILABLE);
        verify(vehicleRepository, never()).save(mockVehicle);
    }

    @Test
    void expireOutdatedQuotations_NoExpiredQuotations_DoesNothing() {
        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(Collections.emptyList());

        QuotationCleanupResponse response = quotationService.expireOutdatedQuotations();

        assertNotNull(response);
        assertEquals(0, response.expiredQuotations());
        assertEquals(0, response.voidedContracts());
        assertEquals(0, response.freedVehicles());

        verify(contractRepository, never()).findDraftContractsBySourceQuotation(any());
        verify(vehicleRepository, never()).save(any());
        verify(quotationRepository, never()).save(any());
    }

    @Test
    void addItemsToQuotation_Success() {
        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);

        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));
        when(catalogService.getItemById(catalogItemId)).thenReturn(mockItem);

        quotationService.addItemsToQuotation(quotationId, Set.of(catalogItemId));

        assertFalse(quotation.getItems().isEmpty());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void addItemsToQuotation_NullOrEmptySet_DoesNothing() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        quotationService.addItemsToQuotation(quotationId, null);
        quotationService.addItemsToQuotation(quotationId, Collections.emptySet());

        verify(quotationRepository, never()).save(any());
        verify(catalogService, never()).getItemById(any());
    }

    @Test
    void removeItemsFromQuotation_Success() {
        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getId()).thenReturn(catalogItemId);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);

        quotation.addItem(new AppliedItem(mockItem));
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        quotationService.removeItemsFromQuotation(quotationId, Set.of(catalogItemId));

        assertTrue(quotation.getItems().isEmpty());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void removeItemsFromQuotation_NullOrEmptySet_DoesNothing() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        quotationService.removeItemsFromQuotation(quotationId, null);
        quotationService.removeItemsFromQuotation(quotationId, Collections.emptySet());

        verify(quotationRepository, never()).save(any());
    }

    @Test
    void updateAppliedItemPrice_Success() {
        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getId()).thenReturn(catalogItemId);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);

        quotation.addItem(new AppliedItem(mockItem));
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        BigDecimal newPrice = BigDecimal.valueOf(50);
        quotationService.updateAppliedItemPrice(quotationId, catalogItemId, newPrice);

        assertEquals(newPrice, quotation.getItems().get(0).getAppliedPrice());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void updateAppliedItemPrice_ItemNotFound() {
        UUID wrongCatalogItemId = UUID.randomUUID();
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        assertThrows(ResourceNotFoundException.class, () -> {
            quotationService.updateAppliedItemPrice(quotationId, wrongCatalogItemId, BigDecimal.TEN);
        });

        verify(quotationRepository, never()).save(any());
    }

    @Test
    void updateQuotation_Success_SameVehicleAndCustomer_NoExtraQueries() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(mockCustomer.getId()).thenReturn(customerId);

        QuotationUpdateRequest request = new QuotationUpdateRequest(
                TODAY.plusDays(7),
                ExpirationPolicy.CUSTOM,
                TODAY,
                vehicleId,
                customerId,
                BigDecimal.ZERO,
                "Note pubbliche",
                "Note interne",
                BigDecimal.valueOf(10000),
                null,
                null);

        assertDoesNotThrow(() -> quotationService.updateQuotation(quotationId, request));

        assertEquals("Note pubbliche", quotation.getPublicNotes());
        assertEquals(TODAY, quotation.getDate());

        verify(vehicleService, never()).getVehicleById(any());
        verify(customerService, never()).getCustomerById(any());

        verify(quotationRepository).save(quotation);
    }

    @Test
    void updateQuotation_Success_DifferentVehicleAndCustomer_WithQueries() {
        when(quotationRepository.findById(quotationId)).thenReturn(Optional.of(quotation));

        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(mockCustomer.getId()).thenReturn(customerId);

        UUID newVehicleId = UUID.randomUUID();
        UUID newCustomerId = UUID.randomUUID();
        Vehicle newMockVehicle = mock(Vehicle.class);
        Customer newMockCustomer = mock(Customer.class);

        when(vehicleService.getVehicleById(newVehicleId)).thenReturn(newMockVehicle);
        when(customerService.getCustomerById(newCustomerId)).thenReturn(newMockCustomer);

        QuotationUpdateRequest request = new QuotationUpdateRequest(
                TODAY.plusDays(7),
                ExpirationPolicy.CUSTOM,
                TODAY,
                newVehicleId,
                newCustomerId,
                BigDecimal.ZERO,
                "Cambio veicolo",
                null,
                BigDecimal.valueOf(15000),
                null,
                null);

        assertDoesNotThrow(() -> quotationService.updateQuotation(quotationId, request));

        assertEquals(newMockVehicle, quotation.getVehicle());
        assertEquals(newMockCustomer, quotation.getCustomer());

        verify(vehicleService).getVehicleById(newVehicleId);
        verify(customerService).getCustomerById(newCustomerId);

        verify(quotationRepository).save(quotation);
    }
}