package com.autosalone.adapters.driving;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.driving.dtos.requests.CustomerRequest;
import com.autosalone.adapters.driving.dtos.responses.CustomerListResponse;
import com.autosalone.adapters.driving.dtos.responses.CustomerResponse;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driving.customer.ForGettingCustomers;
import com.autosalone.application.ports.driving.customer.ForManagingCustomers;
import com.autosalone.domain.models.Customer;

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
@Path("/customers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CustomerController {

    @Inject
    private Clock clock;

    @Inject
    private ForGettingCustomers customerQueries;

    @Inject
    private ForManagingCustomers customerManager;

    @Context
    private SecurityContext securityContext;

    @GET
    @RolesAllowed("OWNER")
    public Response getCustomers(
            @QueryParam("keyword") @Size(max = 50, message = "The keyword must not be over 50 characters") String keyword,
            @QueryParam("isActive") Boolean isActive) {
        List<Customer> customers = customerQueries.getCustomers(keyword, isActive);
        return Response.ok(customers.stream().map(CustomerListResponse::fromEntity).toList()).build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getCustomerById(@PathParam("id") UUID id) {
        Instant now = Instant.now(clock);
        String loggedInUserId = securityContext.getUserPrincipal().getName();

        if (securityContext.isUserInRole("CUSTOMER") && !loggedInUserId.equals(id.toString())) {
            throw new ForbiddenException("You can only access your own profile");
        }

        UserOutput<Customer> output = customerQueries.getCustomerById(id, now);
        return Response.ok(CustomerResponse.fromOutput(output)).build(); // 200 OK
    }

    @POST
    @RolesAllowed("OWNER")
    public Response addCustomer(@Valid CustomerRequest request) {
        UserOutput<Customer> output = customerManager.addCustomer(request.toInput());
        URI location = URI.create("/customers/" + output.user().getId());
        return Response.created(location).entity(CustomerResponse.fromOutput(output)).build(); // 201 Created
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response updateCustomer(@PathParam("id") UUID id, @Valid CustomerRequest request) {
        Instant now = Instant.now(clock);
        UserOutput<Customer> output = customerManager.updateCustomer(id, request.toInput(), now);
        return Response.ok(CustomerResponse.fromOutput(output)).build(); // 200 OK
    }
}