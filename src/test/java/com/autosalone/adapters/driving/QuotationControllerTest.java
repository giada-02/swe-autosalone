package com.autosalone.adapters.driving;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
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

import com.autosalone.adapters.driving.dtos.requests.CatalogItemIdsRequest;
import com.autosalone.adapters.driving.dtos.requests.CatalogItemPriceUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.QuotationUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.driving.dtos.responses.QuotationCustomerResponse;
import com.autosalone.adapters.driving.dtos.responses.QuotationResponse;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.driving.quotation.ForExpiringQuotations;
import com.autosalone.application.ports.driving.quotation.ForGettingQuotations;
import com.autosalone.application.ports.driving.quotation.ForManagingQuotationItems;
import com.autosalone.application.ports.driving.quotation.ForManagingQuotations;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.ExpirationPolicy;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Quotation;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class QuotationControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForGettingQuotations quotationQueries;

    @Mock
    private ForManagingQuotations quotationManager;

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

    private Quotation mockQuotation;

    @BeforeEach
    void setUp() {
        quotationId = UUID.randomUUID();
        vehicleId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        itemId = UUID.randomUUID();

        mockQuotation = mock(Quotation.class);
    }

    @Test
    void getQuotations_AsOwner_Returns200AndList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        List<QuotationStatus> statusList = List.of(QuotationStatus.DRAFT, QuotationStatus.ISSUED);
        when(quotationQueries.getQuotations(TODAY, TODAY, false, vehicleId, customerId, statusList, TODAY))
                .thenReturn(List.of(mockQuotation));

        Response response = quotationController.getQuotations(TODAY.toString(), TODAY.toString(), false, vehicleId,
                customerId, statusList);

        assertEquals(200, response.getStatus());

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(QuotationResponse.class, body.get(0));

        verify(quotationQueries).getQuotations(TODAY, TODAY, false, vehicleId, customerId, statusList, TODAY);
    }

    @Test
    void getQuotations_AsCustomer_EmptyStatusList_UsesDefaults() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        List<QuotationStatus> statusList = List.of(QuotationStatus.ISSUED, QuotationStatus.ACCEPTED,
                QuotationStatus.EXPIRED, QuotationStatus.VOIDED);

        when(quotationQueries.getQuotations(TODAY, TODAY, false, vehicleId, customerId, statusList, TODAY))
                .thenReturn(List.of(mockQuotation));

        Response response = quotationController.getQuotations(TODAY.toString(), TODAY.toString(), false, vehicleId,
                null,
                List.of());

        assertEquals(200, response.getStatus());

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(QuotationCustomerResponse.class, body.get(0));

        verify(quotationQueries).getQuotations(TODAY, TODAY, false, vehicleId, customerId, statusList, TODAY);
    }

    @Test
    void getQuotations_AsCustomer_RemovesDraftFromStatusList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        List<QuotationStatus> statusList = List.of(QuotationStatus.DRAFT, QuotationStatus.ISSUED);
        List<QuotationStatus> expectedStatusList = List.of(QuotationStatus.ISSUED);

        when(quotationQueries.getQuotations(TODAY, TODAY, false, vehicleId, customerId, expectedStatusList, TODAY))
                .thenReturn(List.of(mockQuotation));

        Response response = quotationController.getQuotations(TODAY.toString(), TODAY.toString(), false, vehicleId,
                null, statusList);

        assertEquals(200, response.getStatus());

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(QuotationCustomerResponse.class, body.get(0));

        verify(quotationQueries).getQuotations(TODAY, TODAY, false, vehicleId, customerId,
                expectedStatusList, TODAY);
    }

    @Test
    void getQuotationById_AsOwner_Returns200AndQuotation() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        when(quotationQueries.getQuotationById(quotationId)).thenReturn(mockQuotation);

        Response response = quotationController.getQuotationById(quotationId);

        assertEquals(200, response.getStatus());
        assertInstanceOf(QuotationResponse.class, response.getEntity());
        verify(quotationQueries).getQuotationById(quotationId);
    }

    @Test
    void getQuotationById_AsCustomer_Returns200AndQuotation() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(quotationQueries.getQuotationById(quotationId)).thenReturn(mockQuotation);
        when(mockQuotation.getCustomer()).thenReturn(mock(Customer.class));
        when(mockQuotation.getCustomer().getId()).thenReturn(customerId);
        when(mockQuotation.getStatus(TODAY)).thenReturn(QuotationStatus.ISSUED);

        Response response = quotationController.getQuotationById(quotationId);

        assertEquals(200, response.getStatus());
        assertInstanceOf(QuotationCustomerResponse.class, response.getEntity());
    }

    @Test
    void getQuotationById_AsCustomer_WhenNotOwned_ThrowsForbiddenException() {
        UUID anotherCustomerId = UUID.randomUUID();
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(quotationQueries.getQuotationById(quotationId)).thenReturn(mockQuotation);
        when(mockQuotation.getCustomer()).thenReturn(mock(Customer.class));
        when(mockQuotation.getCustomer().getId()).thenReturn(anotherCustomerId);

        assertThrows(ForbiddenException.class, () -> quotationController.getQuotationById(quotationId));

        verify(quotationQueries).getQuotationById(quotationId);
    }

    @Test
    void getQuotationById_AsCustomer_WhenStatusDraft_ThrowsForbiddenException() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(quotationQueries.getQuotationById(quotationId)).thenReturn(mockQuotation);
        when(mockQuotation.getCustomer()).thenReturn(mock(Customer.class));
        when(mockQuotation.getCustomer().getId()).thenReturn(customerId);
        when(mockQuotation.getStatus(TODAY)).thenReturn(QuotationStatus.DRAFT);

        assertThrows(ForbiddenException.class, () -> quotationController.getQuotationById(quotationId));
    }

    @Test
    void addQuotation_Returns201AndLocationHeader() {
        SalesDocumentCreateRequest request = new SalesDocumentCreateRequest(vehicleId, customerId);
        when(quotationManager.addQuotation(vehicleId, customerId, TODAY)).thenReturn(mockQuotation);
        when(mockQuotation.getId()).thenReturn(quotationId);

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
        when(quotationManager.updateQuotation(quotationId, request.toInput())).thenReturn(mockQuotation);

        Response response = quotationController.updateQuotation(quotationId, request);

        assertEquals(200, response.getStatus());
        verify(quotationManager).updateQuotation(quotationId, request.toInput());
    }

    @Test
    void cloneQuotation_Returns201AndLocationHeader() {
        when(quotationManager.cloneQuotation(quotationId, TODAY)).thenReturn(mockQuotation);
        when(mockQuotation.getId()).thenReturn(quotationId);
        Response response = quotationController.cloneQuotation(quotationId);
        assertEquals(201, response.getStatus());
        assertTrue(response.getLocation().toString().endsWith("/quotations/" + quotationId));
    }

    @Test
    void issueQuotation_Returns200() {
        when(quotationManager.issueQuotation(quotationId, TODAY)).thenReturn(mockQuotation);
        Response response = quotationController.issueQuotation(quotationId);
        assertEquals(200, response.getStatus());
        verify(quotationManager).issueQuotation(quotationId, TODAY);
    }

    @Test
    void archiveQuotation_Returns200() {
        when(quotationManager.archiveQuotation(quotationId, TODAY)).thenReturn(mockQuotation);
        Response response = quotationController.archiveQuotation(quotationId);
        assertEquals(200, response.getStatus());
        verify(quotationManager).archiveQuotation(quotationId, TODAY);
    }

    @Test
    void unarchiveQuotation_Returns200() {
        when(quotationManager.unarchiveQuotation(quotationId)).thenReturn(mockQuotation);
        Response response = quotationController.unarchiveQuotation(quotationId);
        assertEquals(200, response.getStatus());
        verify(quotationManager).unarchiveQuotation(quotationId);
    }

    // items

    @Test
    void addItemsToQuotation_Returns200() {
        CatalogItemIdsRequest request = new CatalogItemIdsRequest(Set.of(itemId));
        when(quotationItems.addItemsToQuotation(quotationId, Set.of(itemId))).thenReturn(mockQuotation);

        Response response = quotationController.addItemsToQuotation(quotationId, request);

        assertEquals(200, response.getStatus());
        verify(quotationItems).addItemsToQuotation(quotationId, Set.of(itemId));
    }

    @Test
    void updateAppliedItemPrice_Returns200() {
        CatalogItemPriceUpdateRequest request = new CatalogItemPriceUpdateRequest(BigDecimal.TEN);
        when(quotationItems.updateAppliedItemPrice(quotationId, itemId, BigDecimal.TEN))
                .thenReturn(mockQuotation);

        Response response = quotationController.updateAppliedItemPrice(quotationId, itemId, request);

        assertEquals(200, response.getStatus());
        verify(quotationItems).updateAppliedItemPrice(quotationId, itemId, BigDecimal.TEN);
    }

    @Test
    void removeItemsFromQuotation_Returns200() {
        CatalogItemIdsRequest request = new CatalogItemIdsRequest(Set.of(itemId));
        when(quotationItems.removeItemsFromQuotation(quotationId, Set.of(itemId))).thenReturn(mockQuotation);

        Response response = quotationController.removeItemsFromQuotation(quotationId, request);

        assertEquals(200, response.getStatus());
        verify(quotationItems).removeItemsFromQuotation(quotationId, Set.of(itemId));
    }

    @Test
    void expireOutdatedQuotations_Returns200AndCleanupResponse() {
        QuotationCleanupResult result = new QuotationCleanupResult(3, 1, 2);
        when(quotationExpiration.expireOutdatedQuotations(TODAY)).thenReturn(result);

        Response response = quotationController.expireOutdatedQuotations();

        assertEquals(200, response.getStatus());
        assertEquals(result, response.getEntity());
        verify(quotationExpiration).expireOutdatedQuotations(TODAY);
    }
}