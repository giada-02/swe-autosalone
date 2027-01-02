package com.autosalone.adapters.driving;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.driving.dtos.requests.OwnerRequest;
import com.autosalone.adapters.driving.dtos.responses.OwnerListResponse;
import com.autosalone.adapters.driving.dtos.responses.OwnerResponse;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driving.owner.ForGettingOwners;
import com.autosalone.application.ports.driving.owner.ForManagingOwners;
import com.autosalone.domain.models.Owner;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
@Path("/owners")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OwnerController {

    @Inject
    private Clock clock;

    @Inject
    private ForGettingOwners ownerQueries;

    @Inject
    private ForManagingOwners ownerManager;

    @GET
    @RolesAllowed("OWNER")
    public Response getOwners(@QueryParam("isActive") Boolean isActive) {
        List<Owner> owners = ownerQueries.getOwners(isActive);
        return Response.ok(owners.stream().map(OwnerListResponse::fromEntity).toList()).build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response getOwnerById(@PathParam("id") UUID id) {
        Instant now = Instant.now(clock);
        UserOutput<Owner> output = ownerQueries.getOwnerById(id, now);
        return Response.ok(OwnerResponse.fromOutput(output)).build(); // 200 OK
    }

    @POST
    @RolesAllowed("OWNER")
    public Response addOwner(@Valid OwnerRequest request) {
        UserOutput<Owner> output = ownerManager.addOwner(request.toInput());

        URI location = URI.create("/owners/" + output.user().getId());
        return Response.created(location).entity(OwnerResponse.fromOutput(output)).build(); // 201 Created
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response updateOwner(@PathParam("id") UUID id, @Valid OwnerRequest request) {
        Instant now = Instant.now(clock);
        UserOutput<Owner> output = ownerManager.updateOwner(id, request.toInput(), now);
        return Response.ok(OwnerResponse.fromOutput(output)).build(); // 200 OK
    }
}