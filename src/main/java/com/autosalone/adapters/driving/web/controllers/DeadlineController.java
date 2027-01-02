package com.autosalone.adapters.driving.web.controllers;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.driving.web.dtos.requests.DeadlineCompletionRequest;
import com.autosalone.adapters.driving.web.dtos.requests.DeadlineRequest;
import com.autosalone.adapters.driving.web.dtos.responses.DeadlineCompletionResponse;
import com.autosalone.adapters.driving.web.dtos.responses.DeadlineResponse;
import com.autosalone.adapters.driving.web.utils.DateParser;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.DeadlineCompletionResult;
import com.autosalone.application.ports.driving.deadline.ForGettingDeadlines;
import com.autosalone.application.ports.driving.deadline.ForManagingDeadlines;
import com.autosalone.application.ports.driving.vehicle.ForGettingVehicles;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Deadline;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ApplicationScoped
@Path("/deadlines")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class DeadlineController {

    @Inject
    Clock clock;

    @Inject
    private ForGettingDeadlines deadlineQueries;

    @Inject
    private ForManagingDeadlines deadlineManager;

    @Inject
    private ForGettingVehicles vehicleQueries;

    @Context
    private SecurityContext securityContext;

    @GET
    @Path("/urgent")
    @RolesAllowed("OWNER")
    public Response getUrgentDeadlines(@QueryParam("upToDate") String upToDateString) {
        LocalDate today = LocalDate.now(clock);
        LocalDate upToDate = DateParser.parseDate(upToDateString);
        List<Deadline> deadlines = deadlineQueries.getUrgentDeadlines(upToDate);
        return Response.ok(deadlines.stream()
                .map((deadline) -> DeadlineResponse.fromEntity(deadline, today))
                .toList()).build(); // 200 OK
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response updateDeadline(@PathParam("id") UUID id, @Valid DeadlineRequest request) {
        LocalDate today = LocalDate.now(clock);
        Deadline deadline = deadlineManager.updateDeadline(id, request.toDeadlineInput());
        return Response.ok(DeadlineResponse.fromEntity(deadline, today)).build(); // 200 OK
    }

    @POST
    @Path("/{id}/complete")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response completeDeadline(@PathParam("id") UUID id, @Valid DeadlineCompletionRequest request) {
        LocalDate today = LocalDate.now(clock);
        Deadline deadline = deadlineQueries.getDeadlineById(id);

        if (securityContext.isUserInRole("CUSTOMER")) {
            UUID customerId = UUID.fromString(securityContext.getUserPrincipal().getName());

            if (!vehicleQueries.isVehicleSoldToCustomer(deadline.getVehicle().getId(), customerId)) {
                throw new ForbiddenException("You cannot complete a deadline for a vehicle you do not own");
            }
        } else {
            VehicleStatus status = deadline.getVehicle().getStatus();
            if (status == VehicleStatus.SOLD || status == VehicleStatus.WITHDRAWN) {
                throw new ForbiddenException(
                        "Owners cannot complete deadlines for vehicles that are SOLD or WITHDRAWN");
            }
        }

        DeadlineCompletionResult deadlines = deadlineManager.completeDeadline(id, request.completionDate(),
                request.notes());

        return Response.ok(DeadlineCompletionResponse.fromResult(deadlines, today)).build(); // 200 OK
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response deleteDeadline(@PathParam("id") UUID id) {
        deadlineManager.deleteDeadline(id);
        return Response.noContent().build(); // 204 No Content
    }
}