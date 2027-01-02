package com.autosalone.adapters.driving;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.driving.dtos.requests.DeadlineRequest;
import com.autosalone.adapters.driving.dtos.requests.ExpenseRequest;
import com.autosalone.adapters.driving.dtos.requests.PurchaseTransactionRequest;
import com.autosalone.adapters.driving.dtos.requests.VehicleCreateRequest;
import com.autosalone.adapters.driving.dtos.requests.VehicleUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.VehicleWithdrawRequest;
import com.autosalone.adapters.driving.dtos.responses.DeadlineResponse;
import com.autosalone.adapters.driving.dtos.responses.ExpenseResponse;
import com.autosalone.adapters.driving.dtos.responses.VehicleCustomerResponse;
import com.autosalone.adapters.driving.dtos.responses.VehicleResponse;
import com.autosalone.adapters.driving.utils.DateParser;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.DeadlineOutput;
import com.autosalone.application.ports.driving.deadline.ForGettingDeadlines;
import com.autosalone.application.ports.driving.transaction.ForGettingTransactions;
import com.autosalone.application.ports.driving.vehicle.ForGettingVehicles;
import com.autosalone.application.ports.driving.vehicle.ForManagingVehicleDeadlines;
import com.autosalone.application.ports.driving.vehicle.ForManagingVehicles;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Deadline;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.Vehicle;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ApplicationScoped
@Path("/vehicles")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VehicleController {

    @Inject
    Clock clock;

    @Inject
    private ForGettingVehicles vehicleQueries;

    @Inject
    private ForManagingVehicles vehicleManager;

    @Inject
    private ForManagingVehicleDeadlines vehicleDeadlineManager;

    @Inject
    private ForGettingTransactions transactionQueries;

    @Inject
    private ForGettingDeadlines deadlineQueries;

    @Context
    private SecurityContext securityContext;

    @GET
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getVehicles(
            @QueryParam("keyword") @Size(max = 50, message = "The keyword must not be over 50 characters") String keyword,
            @QueryParam("brand") @Size(max = 255, message = "The keyword must not be over 255 characters") String brand,
            @QueryParam("condition") VehicleCondition condition,
            @QueryParam("maxPrice") BigDecimal maxPrice,
            @QueryParam("isInShowroom") Boolean isInShowroom,
            @QueryParam("statusList") List<VehicleStatus> statusList) {

        if (securityContext.isUserInRole("CUSTOMER")) {
            UUID customerId = UUID.fromString(securityContext.getUserPrincipal().getName());
            List<Vehicle> vehicles = vehicleQueries.getVehiclesForCustomer(customerId);
            return Response.ok(vehicles.stream().map(VehicleCustomerResponse::fromEntity).toList()).build();
        }

        List<Vehicle> vehicles = vehicleQueries.getVehiclesForOwner(keyword, brand, condition, maxPrice,
                isInShowroom, statusList);
        return Response.ok(vehicles.stream().map(VehicleResponse::fromEntity).toList()).build(); // 200 OK
    }

    @GET
    @RolesAllowed("OWNER")
    @Path("/brands")
    public Response getBrands() {
        List<String> brands = vehicleQueries.getAllBrands();
        return Response.ok(brands).build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getVehicleById(@PathParam("id") UUID id) {

        if (securityContext.isUserInRole("CUSTOMER")) {
            UUID customerId = UUID.fromString(securityContext.getUserPrincipal().getName());

            if (!vehicleQueries.isVehicleAssignedToCustomer(id, customerId)) {
                throw new ForbiddenException("You do not have access to this vehicle");
            }

            Vehicle vehicle = vehicleQueries.getVehicleById(id);
            return Response.ok(VehicleCustomerResponse.fromEntity(vehicle)).build();
        }

        Vehicle vehicle = vehicleQueries.getVehicleById(id);
        return Response.ok(VehicleResponse.fromEntity(vehicle)).build(); // 200 OK
    }

    @POST
    @RolesAllowed("OWNER")
    public Response addVehicle(@Valid VehicleCreateRequest request) {
        Vehicle vehicle = vehicleManager.addVehicle(request.toVehicleCreateInput());
        URI location = URI.create("/vehicles/" + vehicle.getId());
        return Response.created(location).entity(VehicleResponse.fromEntity(vehicle)).build(); // 201 Created
    }

    @POST
    @Path("/{id}/purchase-transaction")
    @RolesAllowed("OWNER")
    public Response addPurchaseTransaction(
            @PathParam("id") UUID vehicleId,
            @Valid PurchaseTransactionRequest request) {
        Vehicle vehicle = vehicleManager.addPurchaseTransaction(vehicleId, request.amount(), request.date());
        return Response.ok(VehicleResponse.fromEntity(vehicle)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response updateVehicle(@PathParam("id") UUID id, @Valid VehicleUpdateRequest request) {
        Vehicle vehicle = vehicleManager.updateVehicle(id, request.toVehicleUpdateInput());
        return Response.ok(VehicleResponse.fromEntity(vehicle)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/withdraw")
    @RolesAllowed("OWNER")
    public Response withdrawVehicle(
            @PathParam("id") UUID id, @Valid VehicleWithdrawRequest request) {
        LocalDate today = LocalDate.now(clock);
        Vehicle vehicle = vehicleManager.withdrawVehicle(id, request.reason(), today);
        return Response.ok(VehicleResponse.fromEntity(vehicle)).build(); // 200 OK
    }

    // expenses

    @GET
    @Path("/{id}/expenses")
    @RolesAllowed("OWNER")
    public Response getExpenses(
            @PathParam("id") UUID id) {
        List<Transaction> expenses = transactionQueries.getExpensesByVehicleId(id);
        return Response.ok(expenses.stream().map(ExpenseResponse::fromEntity).toList()).build(); // 200 OK
    }

    @POST
    @Path("/{id}/expenses")
    @RolesAllowed("OWNER")
    public Response addExpense(
            @PathParam("id") UUID id,
            @Valid ExpenseRequest request) {
        Transaction expense = vehicleManager.addExpense(id, request.description(), request.amount(),
                request.date());
        URI location = URI.create("/vehicles/" + id + "/expenses/" + expense.getId());
        return Response.created(location).entity(ExpenseResponse.fromEntity(expense)).build(); // 201 Created
    }

    // inspections and deadlines

    @POST
    @Path("/{id}/standard-inspections")
    @RolesAllowed("OWNER")
    public Response generateStandardInspection(
            @PathParam("id") UUID id,
            @QueryParam("lastInspection") String lastInspectionDateString) {
        LocalDate today = LocalDate.now(clock);
        LocalDate lastInspection = DateParser.parseDate(lastInspectionDateString);
        Deadline deadline = vehicleDeadlineManager.generateStandardInspection(id, lastInspection, today);
        URI location = URI.create("/vehicles/" + id + "/deadlines/" + deadline.getId());
        return Response.created(location)
                .entity(DeadlineResponse.fromEntity(deadline, today))
                .build(); // 201 Created
    }

    @GET
    @Path("/{id}/deadlines")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getDeadlines(
            @PathParam("id") UUID id,
            @QueryParam("completed") @DefaultValue("false") boolean completed) {
        LocalDate today = LocalDate.now(clock);
        UUID currentUserId = UUID.fromString(securityContext.getUserPrincipal().getName());
        boolean isOwner = securityContext.isUserInRole("OWNER");

        if (!isOwner) {
            if (!vehicleQueries.isVehicleSoldToCustomer(id, currentUserId)) {
                throw new ForbiddenException("You do not have access to the deadlines of this vehicle");
            }
        }

        List<DeadlineOutput> outputs = deadlineQueries.getDeadlinesByVehicleId(id, completed, currentUserId,
                isOwner);
        return Response.ok(outputs.stream()
                .map((output) -> DeadlineResponse.fromEntity(output.deadline(), output.includeNotes(), today))
                .toList()).build(); // 200 OK
    }

    @POST
    @Path("/{id}/deadlines")
    @RolesAllowed("OWNER")
    public Response addDeadline(@PathParam("id") UUID id, @Valid DeadlineRequest request) {
        LocalDate today = LocalDate.now(clock);
        Deadline deadline = vehicleDeadlineManager.addDeadline(id, request.toDeadlineInput());
        URI location = URI.create("/vehicles/" + id + "/deadlines/" + deadline.getId());
        return Response.created(location)
                .entity(DeadlineResponse.fromEntity(deadline, today))
                .build(); // 201 Created
    }
}