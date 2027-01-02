package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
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
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.inputs.QuotationUpdateInput;
import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringCatalogItems;
import com.autosalone.application.ports.driven.ForStoringContracts;
import com.autosalone.application.ports.driven.ForStoringCustomers;
import com.autosalone.application.ports.driven.ForStoringQuotations;
import com.autosalone.application.ports.driven.ForStoringVehicles;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Quotation;
import com.autosalone.domain.models.Vehicle;
import com.autosalone.domain.models.catalog.AppliedItem;
import com.autosalone.domain.models.catalog.PurchasableItem;
import com.autosalone.domain.enums.ExpirationPolicy;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.enums.VehicleStatus;

@ExtendWith(MockitoExtension.class)
class QuotationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Mock
    private ForGettingCurrentTime timeProvider;

    @Mock
    private ForStoringQuotations quotationRepository;

    @Mock
    private ForStoringContracts contractRepository;

    @Mock
    private ForStoringVehicles vehicleRepository;

    @Mock
    private ForStoringCustomers customerRepository;

    @Mock
    private ForStoringCatalogItems catalogRepository;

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
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);
        Quotation result = quotationService.getQuotationById(quotationId);
        assertNotNull(result);
        assertEquals(quotation, result);
        verify(quotationRepository).getQuotationById(quotationId);
    }

    @Test
    void getQuotations_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.findQuotations(any(), any(), any(), any(), any(), any(), eq(TODAY)))
                .thenReturn(List.of(quotation));

        List<Quotation> results = quotationService.getQuotations(null, null, null, null, null, null);
        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
        verify(quotationRepository).findQuotations(null, null, null, null, null, null, TODAY);
    }

    // write

    @Test
    void addQuotation_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(vehicleRepository.getVehicleById(vehicleId)).thenReturn(mockVehicle);
        when(customerRepository.getCustomerById(customerId)).thenReturn(mockCustomer);

        Quotation response = quotationService.addQuotation(vehicleId, customerId);
        assertNotNull(response);
        verify(quotationRepository).save(any(Quotation.class));
    }

    @Test
    void cloneQuotation_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);
        when(mockVehicle.getSellingPrice()).thenReturn(new BigDecimal("10000"));

        Quotation response = quotationService.cloneQuotation(quotationId);
        assertNotNull(response);
        verify(quotationRepository).save(any(Quotation.class));
    }

    @Test
    void issueQuotation_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.AVAILABLE);

        quotation.updateExpiration(TODAY.plusDays(10));

        quotationService.issueQuotation(quotationId);

        assertEquals(QuotationStatus.ISSUED, quotation.getStatus(TODAY));
        verify(mockVehicle).setStatus(VehicleStatus.QUOTED);
        verify(vehicleRepository).save(mockVehicle);
        verify(quotationRepository).save(quotation);
    }

    @Test
    void issueQuotation_ForQuotedVehicle_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);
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
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        assertThrows(IllegalStateException.class, () -> {
            quotationService.issueQuotation(quotationId);
        });
        verify(quotationRepository, never()).save(any());
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void archiveQuotation_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        quotationService.archiveQuotation(quotationId);

        assertTrue(quotation.isArchived());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void unarchiveQuotation_Success() {
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);
        quotation.archive(TODAY);

        quotationService.unarchiveQuotation(quotationId);

        assertFalse(quotation.isArchived());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void expireOutdatedQuotations_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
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

        QuotationCleanupResult response = quotationService.expireOutdatedQuotations();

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
        when(timeProvider.today()).thenReturn(TODAY);
        Quotation expiredMock = mock(Quotation.class);

        when(expiredMock.getId()).thenReturn(quotationId);
        when(expiredMock.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getId()).thenReturn(vehicleId);

        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(List.of(expiredMock));
        when(contractRepository.findDraftContractsBySourceQuotation(quotationId)).thenReturn(Collections.emptyList());

        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.QUOTED);
        when(quotationRepository.existsIssuedQuotationForVehicle(vehicleId)).thenReturn(true);

        QuotationCleanupResult response = quotationService.expireOutdatedQuotations();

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
        when(timeProvider.today()).thenReturn(TODAY);
        Quotation expiredMock = mock(Quotation.class);

        when(expiredMock.getId()).thenReturn(quotationId);
        when(expiredMock.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.RESERVED);

        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(List.of(expiredMock));
        when(contractRepository.findDraftContractsBySourceQuotation(quotationId)).thenReturn(Collections.emptyList());

        QuotationCleanupResult response = quotationService.expireOutdatedQuotations();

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
        when(timeProvider.today()).thenReturn(TODAY);
        when(quotationRepository.findExpiredQuotations(TODAY)).thenReturn(Collections.emptyList());

        QuotationCleanupResult response = quotationService.expireOutdatedQuotations();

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

        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);
        when(catalogRepository.getItemById(catalogItemId)).thenReturn(mockItem);

        quotationService.addItemsToQuotation(quotationId, Set.of(catalogItemId));

        assertFalse(quotation.getItems().isEmpty());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void addItemsToQuotation_NullOrEmptySet_DoesNothing() {
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        quotationService.addItemsToQuotation(quotationId, null);
        quotationService.addItemsToQuotation(quotationId, Collections.emptySet());

        verify(quotationRepository, never()).save(any());
        verify(catalogRepository, never()).getItemById(any());
    }

    @Test
    void removeItemsFromQuotation_Success() {
        UUID catalogItemId = UUID.randomUUID();
        PurchasableItem mockItem = mock(PurchasableItem.class);
        when(mockItem.getId()).thenReturn(catalogItemId);
        when(mockItem.getPrice()).thenReturn(BigDecimal.TEN);

        quotation.addItem(new AppliedItem(mockItem));
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        quotationService.removeItemsFromQuotation(quotationId, Set.of(catalogItemId));

        assertTrue(quotation.getItems().isEmpty());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void removeItemsFromQuotation_NullOrEmptySet_DoesNothing() {
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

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
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        BigDecimal newPrice = BigDecimal.valueOf(50);
        quotationService.updateAppliedItemPrice(quotationId, catalogItemId, newPrice);

        assertEquals(newPrice, quotation.getItems().get(0).getAppliedPrice());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void updateAppliedItemPrice_ItemNotFound() {
        UUID wrongCatalogItemId = UUID.randomUUID();
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        assertThrows(ResourceNotFoundException.class, () -> {
            quotationService.updateAppliedItemPrice(quotationId, wrongCatalogItemId, BigDecimal.TEN);
        });

        verify(quotationRepository, never()).save(any());
    }

    @Test
    void updateQuotation_Success_SameVehicleAndCustomer_NoExtraQueries() {
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(mockCustomer.getId()).thenReturn(customerId);

        QuotationUpdateInput request = new QuotationUpdateInput(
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

        verify(vehicleRepository, never()).getVehicleById(any());
        verify(customerRepository, never()).getCustomerById(any());

        verify(quotationRepository).save(quotation);
    }

    @Test
    void updateQuotation_Success_DifferentVehicleAndCustomer_WithQueries() {
        when(quotationRepository.getQuotationById(quotationId)).thenReturn(quotation);

        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(mockCustomer.getId()).thenReturn(customerId);

        UUID newVehicleId = UUID.randomUUID();
        UUID newCustomerId = UUID.randomUUID();
        Vehicle newMockVehicle = mock(Vehicle.class);
        Customer newMockCustomer = mock(Customer.class);

        when(vehicleRepository.getVehicleById(newVehicleId)).thenReturn(newMockVehicle);
        when(customerRepository.getCustomerById(newCustomerId)).thenReturn(newMockCustomer);

        QuotationUpdateInput request = new QuotationUpdateInput(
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

        verify(vehicleRepository).getVehicleById(newVehicleId);
        verify(customerRepository).getCustomerById(newCustomerId);

        verify(quotationRepository).save(quotation);
    }
}