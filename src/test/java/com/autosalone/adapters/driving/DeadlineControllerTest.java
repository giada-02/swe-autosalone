package com.autosalone.adapters.driving;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

import com.autosalone.adapters.driving.dtos.requests.DeadlineCompletionRequest;
import com.autosalone.adapters.driving.dtos.requests.DeadlineRequest;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.DeadlineCompletionResult;
import com.autosalone.application.ports.driving.deadline.ForGettingDeadlines;
import com.autosalone.application.ports.driving.deadline.ForManagingDeadlines;
import com.autosalone.application.ports.driving.vehicle.ForGettingVehicles;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Deadline;
import com.autosalone.domain.models.Vehicle;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class DeadlineControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForGettingDeadlines deadlineQueries;

    @Mock
    private ForManagingDeadlines deadlineManager;

    @Mock
    private ForGettingVehicles vehicleQueries;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Principal principal;

    @InjectMocks
    private DeadlineController deadlineController;

    private UUID deadlineId;
    private Deadline mockDeadline;
    private DeadlineRequest deadlineRequest;
    private DeadlineCompletionRequest completionRequest;

    @BeforeEach
    void setUp() {
        deadlineId = UUID.randomUUID();
        mockDeadline = mock(Deadline.class);
        deadlineRequest = new DeadlineRequest("Revisione", TODAY.plusDays(10), null, false);
        completionRequest = new DeadlineCompletionRequest(TODAY, null);
    }

    @Test
    void getUrgentDeadlines_WithDate_Returns200AndList() {
        LocalDate upToDate = TODAY.plusDays(15);
        String upToDateString = upToDate.toString();
        when(deadlineQueries.getUrgentDeadlines(upToDate, TODAY)).thenReturn(List.of(mockDeadline));

        Response response = deadlineController.getUrgentDeadlines(upToDateString);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(deadlineQueries).getUrgentDeadlines(upToDate, TODAY);
    }

    @Test
    void getUrgentDeadlines_WithNullDate_Returns200AndList() {
        when(deadlineQueries.getUrgentDeadlines(null, TODAY)).thenReturn(List.of(mockDeadline));

        Response response = deadlineController.getUrgentDeadlines(null);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(deadlineQueries).getUrgentDeadlines(null, TODAY);
    }

    @Test
    void updateDeadline_Returns200AndUpdatedDeadline() {
        when(deadlineManager.updateDeadline(deadlineId, deadlineRequest.toDeadlineInput())).thenReturn(mockDeadline);

        Response response = deadlineController.updateDeadline(deadlineId, deadlineRequest);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        verify(deadlineManager).updateDeadline(deadlineId, deadlineRequest.toDeadlineInput());
    }

    @Test
    void completeDeadline_AsOwner_Returns200() {
        Vehicle mockVehicle = asOwnerSetUp();
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.AVAILABLE);

        when(deadlineManager.completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes())).thenReturn(new DeadlineCompletionResult(mockDeadline, null));

        Response response = deadlineController.completeDeadline(deadlineId, completionRequest);

        assertEquals(200, response.getStatus());
        verify(deadlineManager).completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes());
    }

    @Test
    void completeDeadline_AsOwner_WhenVehicleIsSold_ThrowsForbiddenException() {
        Vehicle mockVehicle = asOwnerSetUp();
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.SOLD);

        assertThrows(ForbiddenException.class,
                () -> deadlineController.completeDeadline(deadlineId, completionRequest));

        verify(deadlineManager, never()).completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes());
    }

    @Test
    void completeDeadline_AsOwner_WhenVehicleIsWithdrawn_ThrowsForbiddenException() {
        Vehicle mockVehicle = asOwnerSetUp();
        when(mockVehicle.getStatus()).thenReturn(VehicleStatus.WITHDRAWN);

        assertThrows(ForbiddenException.class,
                () -> deadlineController.completeDeadline(deadlineId, completionRequest));

        verify(deadlineManager, never()).completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes());
    }

    @Test
    void completeDeadline_AsCustomer_Returns200() {
        UUID vehicleId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        asCustomerSetUp(vehicleId, customerId);
        when(vehicleQueries.isVehicleSoldToCustomer(vehicleId, customerId)).thenReturn(true);

        when(deadlineManager.completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes())).thenReturn(new DeadlineCompletionResult(mockDeadline, null));

        Response response = deadlineController.completeDeadline(deadlineId, completionRequest);

        assertEquals(200, response.getStatus());
        verify(deadlineManager).completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes());
    }

    @Test
    void completeDeadline_AsCustomer_WhenVehicleNotSoldToCustomer_ThrowsForbiddenException() {
        UUID vehicleId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        asCustomerSetUp(vehicleId, customerId);
        when(vehicleQueries.isVehicleSoldToCustomer(vehicleId, customerId)).thenReturn(false);

        assertThrows(ForbiddenException.class,
                () -> deadlineController.completeDeadline(deadlineId, completionRequest));

        verify(deadlineManager, never()).completeDeadline(deadlineId, completionRequest.completionDate(),
                completionRequest.notes());
    }

    @Test
    void deleteDeadline_Returns204NoContent() {
        Response response = deadlineController.deleteDeadline(deadlineId);

        assertEquals(204, response.getStatus());
        verify(deadlineManager).deleteDeadline(deadlineId);
    }

    private Vehicle asOwnerSetUp() {
        when(deadlineQueries.getDeadlineById(deadlineId)).thenReturn(mockDeadline);
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);

        Vehicle mockVehicle = mock(Vehicle.class);
        when(mockDeadline.getVehicle()).thenReturn(mockVehicle);
        return mockVehicle;
    }

    private Vehicle asCustomerSetUp(UUID vehicleId, UUID customerId) {
        when(deadlineQueries.getDeadlineById(deadlineId)).thenReturn(mockDeadline);
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        Vehicle mockVehicle = mock(Vehicle.class);
        when(mockDeadline.getVehicle()).thenReturn(mockVehicle);
        when(mockVehicle.getId()).thenReturn(vehicleId);
        return mockVehicle;
    }
}