package com.autosalone.adapters.driving.web.controllers;

import java.util.Map;

import com.autosalone.adapters.driving.web.dtos.requests.ForgotPasswordRequest;
import com.autosalone.adapters.driving.web.dtos.requests.LoginRequest;
import com.autosalone.adapters.driving.web.dtos.requests.ResetPasswordRequest;
import com.autosalone.adapters.driving.web.dtos.requests.SignUpRequest;
import com.autosalone.adapters.driving.web.dtos.responses.TokenResponse;
import com.autosalone.adapters.driving.web.security.JwtTokenProvider;
import com.autosalone.application.ports.driving.auth_token.ForManagingAuthTokens;
import com.autosalone.application.ports.driving.user.ForManagingUsers;
import com.autosalone.domain.models.User;

import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthController {

    @Inject
    private ForManagingUsers userManager;

    @Inject
    private ForManagingAuthTokens authTokenManager;

    @Inject
    private JwtTokenProvider jwtService;

    @POST
    @Path("/login")
    @PermitAll
    public Response login(@Valid LoginRequest request) {
        User user = userManager.login(request.email(), request.password());
        String jwtToken = jwtService.generateToken(user);
        return Response.ok(new TokenResponse(jwtToken)).build(); // 200 OK
    }

    @POST
    @Path("/signup")
    @PermitAll
    public Response signUp(@Valid SignUpRequest request) {
        userManager.completeRegistration(request.token(), request.newPassword());
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/forgot-password")
    @PermitAll
    public Response forgotPassword(@Valid ForgotPasswordRequest request) {
        authTokenManager.sendPasswordResetToken(request.email());
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/reset-password")
    @PermitAll
    public Response resetPassword(@Valid ResetPasswordRequest request) {
        userManager.completePasswordReset(request.token(), request.newPassword());
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/cleanup-tokens")
    @RolesAllowed("OWNER")
    public Response cleanupExpiredTokens() {
        int deletedCount = authTokenManager.deleteExpiredAuthTokens();
        return Response.ok(Map.of("deletedTokens", deletedCount)).build(); // 200 OK
    }
}