package com.autosalone.adapters.driving.web.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.DeadlineRequest;
import com.autosalone.adapters.driving.web.dtos.requests.ExpenseRequest;
import com.autosalone.adapters.driving.web.dtos.requests.PurchaseTransactionRequest;
import com.autosalone.adapters.driving.web.dtos.requests.VehicleCreateRequest;
import com.autosalone.adapters.driving.web.dtos.requests.VehicleUpdateRequest;
import com.autosalone.adapters.driving.web.dtos.requests.VehicleWithdrawRequest;
import com.autosalone.adapters.driving.web.dtos.responses.VehicleCustomerResponse;
import com.autosalone.adapters.driving.web.dtos.responses.VehicleResponse;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.DeadlineOutput;
import com.autosalone.application.ports.driving.deadline.ForGettingDeadlines;
import com.autosalone.application.ports.driving.transaction.ForGettingTransactions;
import com.autosalone.application.ports.driving.vehicle.ForGettingVehicles;
import com.autosalone.application.ports.driving.vehicle.ForManagingVehicleDeadlines;
import com.autosalone.application.ports.driving.vehicle.ForManagingVehicles;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Deadline;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.Vehicle;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForGettingVehicles vehicleQueries;

    @Mock
    private ForManagingVehicles vehicleManager;

    @Mock
    private ForManagingVehicleDeadlines vehicleDeadlineManager;

    @Mock
    private ForGettingTransactions transactionQueries;

    @Mock
    private ForGettingDeadlines deadlineQueries;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Principal principal;

    @InjectMocks
    private VehicleController vehicleController;

    private UUID vehicleId;
    private UUID deadlineId;
    private UUID expenseId;

    private Vehicle mockVehicle;
    private Deadline mockDeadline;
    private Transaction mockExpense;

    private VehicleCreateRequest vehicleCreateRequest;
    private VehicleUpdateRequest vehicleUpdateRequest;

    @BeforeEach
    void setUp() {
        vehicleId = UUID.randomUUID();
        mockVehicle = mock(Vehicle.class);

        deadlineId = UUID.randomUUID();
        mockDeadline = mock(Deadline.class);

        expenseId = UUID.randomUUID();
        mockExpense = mock(Transaction.class);

        vehicleCreateRequest = buildCreateRequest();
        vehicleUpdateRequest = buildUpdateRequest();
    }

    @Test
    void getVehicles_AsOwner_Returns200AndList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        when(vehicleQueries.getVehiclesForOwner("keyword", "Fiat", VehicleCondition.NEW, new BigDecimal("50000"), true,
                List.of(VehicleStatus.AVAILABLE))).thenReturn(List.of(mockVehicle));

        Response response = vehicleController.getVehicles("keyword", "Fiat", VehicleCondition.NEW,
                new BigDecimal("50000"), true, List.of(VehicleStatus.AVAILABLE));

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(vehicleQueries).getVehiclesForOwner("keyword", "Fiat", VehicleCondition.NEW, new BigDecimal("50000"),
                true, List.of(VehicleStatus.AVAILABLE));
    }

    @Test
    void getVehicles_AsCustomer_Returns200AndOverridesFilters() {
        UUID customerId = UUID.randomUUID();
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(vehicleQueries.getVehiclesForCustomer(customerId)).thenReturn(List.of(mockVehicle));

        Response response = vehicleController.getVehicles(null, null, null, null, null, null);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(vehicleQueries).getVehiclesForCustomer(customerId);
    }

    @Test
    void getBrands_Returns200AndList() {
        when(vehicleQueries.getAllBrands()).thenReturn(List.of("Fiat", "BMW"));

        Response response = vehicleController.getBrands();

        assertEquals(200, response.getStatus());
        assertEquals(2, ((List<?>) response.getEntity()).size());
    }

    @Test
    void getVehicleById_AsOwner_Returns200AndVehicle() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        when(vehicleQueries.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Response response = vehicleController.getVehicleById(vehicleId);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        assertInstanceOf(VehicleResponse.class, response.getEntity());
        verify(vehicleQueries).getVehicleById(vehicleId);
    }

    @Test
    void getVehicleById_AsCustomer_Returns200AndVehicle() {
        UUID customerId = UUID.randomUUID();
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(vehicleQueries.isVehicleAssignedToCustomer(vehicleId, customerId)).thenReturn(true);
        when(vehicleQueries.getVehicleById(vehicleId)).thenReturn(mockVehicle);

        Response response = vehicleController.getVehicleById(vehicleId);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        assertInstanceOf(VehicleCustomerResponse.class, response.getEntity());
        verify(vehicleQueries).getVehicleById(vehicleId);
    }

    @Test
    void getVehicleById_AsCustomer_WhenVehicleNotAssignedToCustomer_ThrowsForbiddenException() {
        UUID customerId = UUID.randomUUID();
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(vehicleQueries.isVehicleAssignedToCustomer(vehicleId, customerId)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> vehicleController.getVehicleById(vehicleId));

        verify(vehicleQueries, never()).getVehicleById(any());
        verify(vehicleQueries, never()).getVehicleById(any());
    }

    @Test
    void addVehicle_Returns201AndLocationHeader() {
        when(mockVehicle.getId()).thenReturn(vehicleId);
        when(vehicleManager.addVehicle(vehicleCreateRequest.toVehicleCreateInput())).thenReturn(mockVehicle);

        Response response = vehicleController.addVehicle(vehicleCreateRequest);

        assertEquals(201, response.getStatus());
        assertNotNull(response.getEntity());
        assertInstanceOf(VehicleResponse.class, response.getEntity());
        verify(vehicleManager).addVehicle(vehicleCreateRequest.toVehicleCreateInput());

        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/vehicles/" + vehicleId));
    }

    @Test
    void addPurchaseTransaction_Returns200AndVehicle() {
        PurchaseTransactionRequest purchaseRequest = new PurchaseTransactionRequest(new BigDecimal("10000"), TODAY);
        when(vehicleManager.addPurchaseTransaction(vehicleId, purchaseRequest.amount(), purchaseRequest.date()))
                .thenReturn(mockVehicle);

        Response response = vehicleController.addPurchaseTransaction(vehicleId, purchaseRequest);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        verify(vehicleManager).addPurchaseTransaction(vehicleId, purchaseRequest.amount(), purchaseRequest.date());
    }

    @Test
    void updateVehicle_Returns200AndUpdatedVehicle() {
        when(vehicleManager.updateVehicle(vehicleId, vehicleUpdateRequest.toVehicleUpdateInput()))
                .thenReturn(mockVehicle);

        Response response = vehicleController.updateVehicle(vehicleId, vehicleUpdateRequest);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        verify(vehicleManager).updateVehicle(vehicleId, vehicleUpdateRequest.toVehicleUpdateInput());
    }

    @Test
    void withdrawVehicle_Returns204NoContent() {
        String withdrawalReason = "Danneggiata";
        VehicleWithdrawRequest withdrawRequest = new VehicleWithdrawRequest(withdrawalReason);
        when(vehicleManager.withdrawVehicle(vehicleId, withdrawRequest.reason())).thenReturn(mockVehicle);

        Response response = vehicleController.withdrawVehicle(vehicleId, withdrawRequest);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        verify(vehicleManager).withdrawVehicle(vehicleId, withdrawalReason);
    }

    // expenses

    @Test
    void getExpenses_Returns200AndList() {
        when(transactionQueries.getExpensesByVehicleId(vehicleId)).thenReturn(List.of(mockExpense));
        when(mockExpense.getVehicle()).thenReturn(mockVehicle);
        when(mockExpense.getVehicle().getId()).thenReturn(vehicleId);

        Response response = vehicleController.getExpenses(vehicleId);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(transactionQueries).getExpensesByVehicleId(vehicleId);
    }

    @Test
    void addExpense_Returns201AndLocationHeader() {
        when(mockExpense.getId()).thenReturn(expenseId);
        ExpenseRequest expenseRequest = new ExpenseRequest("Carrozziere", new BigDecimal("500"), TODAY);
        when(vehicleManager.addExpense(vehicleId, "Carrozziere", new BigDecimal("500"), TODAY))
                .thenReturn(mockExpense);
        when(mockExpense.getVehicle()).thenReturn(mockVehicle);
        when(mockExpense.getVehicle().getId()).thenReturn(vehicleId);

        Response response = vehicleController.addExpense(vehicleId, expenseRequest);

        assertEquals(201, response.getStatus());
        assertNotNull(response.getEntity());

        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/vehicles/" + vehicleId + "/expenses/" + expenseId));
    }

    // inspections and deadlines

    @Test
    void generateStandardInspection_Returns201AndLocationHeader() {
        when(mockDeadline.getId()).thenReturn(deadlineId);
        LocalDate lastInspection = TODAY.minusYears(1);
        String lastInspectionDateString = lastInspection.toString();
        when(vehicleDeadlineManager.generateStandardInspection(vehicleId, lastInspection))
                .thenReturn(mockDeadline);

        Response response = vehicleController.generateStandardInspection(vehicleId, lastInspectionDateString);

        assertEquals(201, response.getStatus());
        assertNotNull(response.getEntity());

        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/vehicles/" + vehicleId + "/deadlines/" + deadlineId));
    }

    @Test
    void getDeadlines_AsOwner_Returns200AndList() {
        UUID ownerId = UUID.randomUUID();
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(ownerId.toString());
        when(securityContext.isUserInRole("OWNER")).thenReturn(true);
        DeadlineOutput deadlineOutput = new DeadlineOutput(mockDeadline, true);
        when(deadlineQueries.getDeadlinesByVehicleId(vehicleId, false, ownerId, true))
                .thenReturn(List.of(deadlineOutput));

        Response response = vehicleController.getDeadlines(vehicleId, false);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(deadlineQueries).getDeadlinesByVehicleId(vehicleId, false, ownerId, true);
    }

    @Test
    void getDeadlines_AsCustomer_Returns200AndList() {
        UUID customerId = UUID.randomUUID();
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());
        when(securityContext.isUserInRole("OWNER")).thenReturn(false);

        when(vehicleQueries.isVehicleSoldToCustomer(vehicleId, customerId)).thenReturn(true);

        DeadlineOutput deadlineOutput = new DeadlineOutput(mockDeadline, false);
        when(deadlineQueries.getDeadlinesByVehicleId(vehicleId, true, customerId, false))
                .thenReturn(List.of(deadlineOutput));

        Response response = vehicleController.getDeadlines(vehicleId, true);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(deadlineQueries).getDeadlinesByVehicleId(vehicleId, true, customerId, false);
    }

    @Test
    void getDeadlines_AsCustomer_WhenVehicleNotSoldToCustomer_ThrowsForbiddenException() {
        UUID customerId = UUID.randomUUID();
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());
        when(securityContext.isUserInRole("OWNER")).thenReturn(false);

        when(vehicleQueries.isVehicleSoldToCustomer(vehicleId, customerId)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> vehicleController.getDeadlines(vehicleId, false));

        verify(deadlineQueries, never()).getDeadlinesByVehicleId(any(), anyBoolean(), any(), anyBoolean());
    }

    @Test
    void addDeadline_Returns201AndLocationHeader() {
        when(mockDeadline.getId()).thenReturn(deadlineId);
        DeadlineRequest deadlineRequest = new DeadlineRequest("Tagliando", TODAY, null, false);
        when(vehicleDeadlineManager.addDeadline(vehicleId, deadlineRequest.toDeadlineInput()))
                .thenReturn(mockDeadline);

        Response response = vehicleController.addDeadline(vehicleId, deadlineRequest);

        assertEquals(201, response.getStatus());
        assertNotNull(response.getEntity());

        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/vehicles/" + vehicleId + "/deadlines/" + deadlineId));
    }

    // helper methods

    private VehicleCreateRequest buildCreateRequest() {
        return new VehicleCreateRequest("Fiat", "Panda", "Bianco", VehicleCondition.NEW,
                new BigDecimal("45000"), null, null, null, null, true, null);
    }

    private VehicleUpdateRequest buildUpdateRequest() {
        return new VehicleUpdateRequest("Fiat", "Panda", "Bianco", VehicleCondition.NEW,
                new BigDecimal("45000"), null, null, null, null, true);
    }
}