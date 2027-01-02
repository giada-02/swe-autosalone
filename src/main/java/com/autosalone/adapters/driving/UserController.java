package com.autosalone.adapters.driving;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.autosalone.adapters.driving.dtos.requests.PasswordUpdateRequest;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.ports.driving.auth_token.ForManagingAuthTokens;
import com.autosalone.application.ports.driving.user.ForManagingUsers;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserController {

    @Inject
    Clock clock;

    @Inject
    private ForManagingUsers userManager;

    @Inject
    private ForManagingAuthTokens authTokenManager;

    @Context
    private SecurityContext securityContext;

    @PUT
    @Path("/{id}/password")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response updatePassword(@PathParam("id") UUID id, @Valid PasswordUpdateRequest request) {
        Instant now = Instant.now(clock);
        String loggedInUserId = securityContext.getUserPrincipal().getName();

        if (!loggedInUserId.equals(id.toString())) {
            throw new ForbiddenException("You can only update your own password");
        }

        userManager.updatePassword(id, request.currentPassword(), request.newPassword(), now);
        return Response.noContent().build(); // 204 No Content
    }

    @PUT
    @Path("/{id}/deactivate")
    @RolesAllowed("OWNER")
    public Response deactivateUser(@PathParam("id") UUID id) {
        Instant now = Instant.now(clock);
        userManager.deactivateUser(id, now);
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/{id}/invite")
    @RolesAllowed("OWNER")
    public Response sendRegistrationInvite(@PathParam("id") UUID id) {
        Instant now = Instant.now(clock);
        authTokenManager.sendRegistrationToken(id, now);
        return Response.noContent().build(); // 204 No Content
    }
}