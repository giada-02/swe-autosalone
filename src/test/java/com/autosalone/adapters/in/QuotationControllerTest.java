package com.autosalone.adapters.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.in.dtos.requests.CatalogItemIdsRequest;
import com.autosalone.adapters.in.dtos.requests.CatalogItemPriceUpdateRequest;
import com.autosalone.adapters.in.dtos.requests.QuotationUpdateRequest;
import com.autosalone.adapters.in.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.in.dtos.responses.CustomerResponse;
import com.autosalone.adapters.in.dtos.responses.QuotationCleanupResponse;
import com.autosalone.adapters.in.dtos.responses.QuotationCustomerResponse;
import com.autosalone.adapters.in.dtos.responses.QuotationResponse;
import com.autosalone.application.ports.in.quotation.ForExpiringQuotations;
import com.autosalone.application.ports.in.quotation.ForGettingQuotations;
import com.autosalone.application.ports.in.quotation.ForManagingQuotationItems;
import com.autosalone.application.ports.in.quotation.ForManagingQuotations;
import com.autosalone.domain.enums.ExpirationPolicy;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.exceptions.ForbiddenException;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class QuotationControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Mock
    private ForGettingQuotations quotationQueries;

    @Mock
    private ForManagingQuotations quotationManagement;

    @Mock
    private ForManagingQuotationItems quotationItems;

    @Mock
    private ForExpiringQuotations quotationExpiration;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Principal principal;

    @InjectMocks
    private QuotationController quotationController;

    private UUID quotationId;
    private UUID vehicleId;
    private UUID customerId;
    private UUID itemId;

    private QuotationResponse quotationResponse;
    private QuotationCustomerResponse quotationCustomerResponse;

    @BeforeEach
    void setUp() {
        quotationId = UUID.randomUUID();
        vehicleId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        itemId = UUID.randomUUID();

        quotationResponse = buildQuotationResponse(quotationId);
        quotationCustomerResponse = buildQuotationCustomerResponse(quotationId);
    }

    @Test
    void getQuotations_AsOwner_Returns200AndList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        List<QuotationStatus> statusList = List.of(QuotationStatus.DRAFT, QuotationStatus.ISSUED);
        when(quotationQueries.getQuotationsForOwner(TODAY, TODAY, false, vehicleId, customerId, statusList))
                .thenReturn(List.of(quotationResponse));

        Response response = quotationController.getQuotations(TODAY.toString(), TODAY.toString(), false, vehicleId,
                customerId, statusList);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(quotationQueries).getQuotationsForOwner(TODAY, TODAY, false, vehicleId, customerId, statusList);
    }

    @Test
    void getQuotations_AsCustomer_EmptyStatusList_UsesDefaults() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        List<QuotationStatus> statusList = List.of(QuotationStatus.ISSUED, QuotationStatus.ACCEPTED,
                QuotationStatus.EXPIRED, QuotationStatus.VOIDED);

        when(quotationQueries.getQuotationsForCustomer(TODAY, TODAY, false, vehicleId, customerId, statusList))
                .thenReturn(List.of(quotationCustomerResponse));

        Response response = quotationController.getQuotations(TODAY.toString(), TODAY.toString(), false, vehicleId,
                null,
                List.of());

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(quotationQueries).getQuotationsForCustomer(TODAY, TODAY, false, vehicleId, customerId, statusList);
    }

    @Test
    void getQuotations_AsCustomer_RemovesDraftFromStatusList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        List<QuotationStatus> statusList = List.of(QuotationStatus.DRAFT, QuotationStatus.ISSUED);
        List<QuotationStatus> expectedStatusList = List.of(QuotationStatus.ISSUED);

        when(quotationQueries.getQuotationsForCustomer(TODAY, TODAY, false, vehicleId, customerId, expectedStatusList))
                .thenReturn(List.of(quotationCustomerResponse));

        Response response = quotationController.getQuotations(TODAY.toString(), TODAY.toString(), false, vehicleId,
                null, statusList);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(quotationQueries).getQuotationsForCustomer(TODAY, TODAY, false, vehicleId, customerId,
                expectedStatusList);
    }

    @Test
    void getQuotationById_AsOwner_Returns200AndQuotation() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        when(quotationQueries.getQuotationResponseById(quotationId)).thenReturn(quotationResponse);

        Response response = quotationController.getQuotationById(quotationId);

        assertEquals(200, response.getStatus());
        assertEquals(quotationResponse, response.getEntity());
        verify(quotationQueries).getQuotationResponseById(quotationId);
    }

    @Test
    void getQuotationById_AsCustomer_Returns200AndQuotation() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        CustomerResponse customerResponse = new CustomerResponse(customerId, "Mario", "Rossi", "0123456789", null,
                false, null, null, null, null, false);

        QuotationCustomerResponse quotationCustomerResponse = new QuotationCustomerResponse(quotationId,
                TODAY.toString(), QuotationStatus.ISSUED, null, customerResponse, null, null, null, null, null, null,
                null, null, null, null, null);

        when(quotationQueries.getQuotationCustomerResponseById(quotationId)).thenReturn(quotationCustomerResponse);

        Response response = quotationController.getQuotationById(quotationId);

        assertEquals(200, response.getStatus());
        assertEquals(quotationCustomerResponse, response.getEntity());
    }

    @Test
    void getQuotationById_AsCustomer_WhenNotOwned_ThrowsForbiddenException() {
        UUID anotherCustomerId = UUID.randomUUID();
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        CustomerResponse customerResponse = new CustomerResponse(anotherCustomerId, "Luigi", "Verdi", "1234567890",
                null, false, null, null, null, null, false);

        QuotationCustomerResponse quotationCustomerResponse = new QuotationCustomerResponse(quotationId,
                TODAY.toString(), QuotationStatus.ISSUED, null, customerResponse, null, null, null, null, null, null,
                null, null, null, null, null);

        when(quotationQueries.getQuotationCustomerResponseById(quotationId)).thenReturn(quotationCustomerResponse);

        assertThrows(ForbiddenException.class, () -> quotationController.getQuotationById(quotationId));

        verify(quotationQueries).getQuotationCustomerResponseById(quotationId);
    }

    @Test
    void getQuotationById_AsCustomer_WhenStatusDraft_ThrowsForbiddenException() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        CustomerResponse customerResponse = new CustomerResponse(customerId, "Mario", "Rossi", "0123456789", null,
                false, null, null, null, null, false);

        QuotationCustomerResponse quotationCustomerResponse = new QuotationCustomerResponse(quotationId,
                TODAY.toString(), QuotationStatus.DRAFT, null, customerResponse, null, null, null, null, null, null,
                null, null, null, null, null);

        when(quotationQueries.getQuotationCustomerResponseById(quotationId)).thenReturn(quotationCustomerResponse);

        assertThrows(ForbiddenException.class, () -> quotationController.getQuotationById(quotationId));
    }

    @Test
    void addQuotation_Returns201AndLocationHeader() {
        SalesDocumentCreateRequest request = new SalesDocumentCreateRequest(vehicleId, customerId);
        when(quotationManagement.addQuotation(request)).thenReturn(quotationResponse);

        Response response = quotationController.addQuotation(request);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/quotations/" + quotationId));
    }

    @Test
    void updateQuotation_Returns200() {
        QuotationUpdateRequest request = new QuotationUpdateRequest(TODAY, ExpirationPolicy.CUSTOM, TODAY, vehicleId,
                customerId, BigDecimal.ZERO, "Pub", "Int", BigDecimal.TEN, null, null);
        when(quotationManagement.updateQuotation(quotationId, request)).thenReturn(quotationResponse);

        Response response = quotationController.updateQuotation(quotationId, request);

        assertEquals(200, response.getStatus());
        verify(quotationManagement).updateQuotation(quotationId, request);
    }

    @Test
    void cloneQuotation_Returns201AndLocationHeader() {
        when(quotationManagement.cloneQuotation(quotationId)).thenReturn(quotationResponse);

        Response response = quotationController.cloneQuotation(quotationId);

        assertEquals(201, response.getStatus());
        assertTrue(response.getLocation().toString().endsWith("/quotations/" + quotationId));
    }

    @Test
    void issueQuotation_Returns200() {
        when(quotationManagement.issueQuotation(quotationId)).thenReturn(quotationResponse);
        Response response = quotationController.issueQuotation(quotationId);
        assertEquals(200, response.getStatus());
    }

    @Test
    void archiveQuotation_Returns200() {
        when(quotationManagement.archiveQuotation(quotationId)).thenReturn(quotationResponse);
        Response response = quotationController.archiveQuotation(quotationId);
        assertEquals(200, response.getStatus());
    }

    @Test
    void unarchiveQuotation_Returns200() {
        when(quotationManagement.unarchiveQuotation(quotationId)).thenReturn(quotationResponse);
        Response response = quotationController.unarchiveQuotation(quotationId);
        assertEquals(200, response.getStatus());
    }

    // items

    @Test
    void addItemsToQuotation_Returns200() {
        CatalogItemIdsRequest request = new CatalogItemIdsRequest(Set.of(itemId));
        when(quotationItems.addItemsToQuotation(quotationId, Set.of(itemId))).thenReturn(quotationResponse);

        Response response = quotationController.addItemsToQuotation(quotationId, request);

        assertEquals(200, response.getStatus());
        verify(quotationItems).addItemsToQuotation(quotationId, Set.of(itemId));
    }

    @Test
    void updateAppliedItemPrice_Returns200() {
        CatalogItemPriceUpdateRequest request = new CatalogItemPriceUpdateRequest(BigDecimal.TEN);
        when(quotationItems.updateAppliedItemPrice(quotationId, itemId, BigDecimal.TEN))
                .thenReturn(quotationResponse);

        Response response = quotationController.updateAppliedItemPrice(quotationId, itemId, request);

        assertEquals(200, response.getStatus());
        verify(quotationItems).updateAppliedItemPrice(quotationId, itemId, BigDecimal.TEN);
    }

    @Test
    void removeItemsFromQuotation_Returns200() {
        CatalogItemIdsRequest request = new CatalogItemIdsRequest(Set.of(itemId));
        when(quotationItems.removeItemsFromQuotation(quotationId, Set.of(itemId))).thenReturn(quotationResponse);

        Response response = quotationController.removeItemsFromQuotation(quotationId, request);

        assertEquals(200, response.getStatus());
        verify(quotationItems).removeItemsFromQuotation(quotationId, Set.of(itemId));
    }

    @Test
    void expireOutdatedQuotations_Returns200AndCleanupResponse() {
        QuotationCleanupResponse cleanupResponse = new QuotationCleanupResponse(3, 1, 2);
        when(quotationExpiration.expireOutdatedQuotations()).thenReturn(cleanupResponse);

        Response response = quotationController.expireOutdatedQuotations();

        assertEquals(200, response.getStatus());
        assertEquals(cleanupResponse, response.getEntity());
        verify(quotationExpiration).expireOutdatedQuotations();
    }

    // helper methods

    private QuotationResponse buildQuotationResponse(UUID id) {
        return new QuotationResponse(id, null, null, null, null, null, null, false, null,
                null, null, null, null, null, null, null, null, null);
    }

    private QuotationCustomerResponse buildQuotationCustomerResponse(UUID id) {
        return new QuotationCustomerResponse(id, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null);
    }
}