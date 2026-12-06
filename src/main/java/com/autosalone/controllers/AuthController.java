package com.autosalone.controllers;

import java.util.Map;

import com.autosalone.adapters.in.dtos.auth.ForgotPasswordRequest;
import com.autosalone.adapters.in.dtos.auth.LoginRequest;
import com.autosalone.adapters.in.dtos.auth.ResetPasswordRequest;
import com.autosalone.adapters.in.dtos.auth.SignUpRequest;
import com.autosalone.adapters.in.dtos.auth.TokenResponse;
import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.services.AuthTokenService;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;
import com.autosalone.services.EmailService;
import com.autosalone.services.JwtService;
import com.autosalone.services.UserService;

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
    private UserService userService;

    @Inject
    private AuthTokenService authTokenService;

    @Inject
    private JwtService jwtService;

    @Inject
    private EmailService emailService;

    @POST
    @Path("/login")
    @PermitAll
    public Response login(@Valid LoginRequest request) {
        User user = userService.login(request.email(), request.password());

        String jwtToken = jwtService.generateToken(user);

        return Response.ok(new TokenResponse(jwtToken)).build(); // 200 OK
    }

    @POST
    @Path("/signup")
    @PermitAll
    public Response signUp(@Valid SignUpRequest request) {
        userService.completeRegistration(request.token(), request.newPassword());
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/forgot-password")
    @PermitAll
    public Response forgotPassword(@Valid ForgotPasswordRequest request) {
        try {
            User user = userService.getUserByEmail(request.email());
            AuthToken token = authTokenService.createPasswordResetToken(user);

            if (token != null)
                emailService.sendPasswordReset(user.getEmail(), token.getToken());

        } catch (ResourceNotFoundException e) {
            // ignorato per sicurezza
        }

        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/reset-password")
    @PermitAll
    public Response resetPassword(@Valid ResetPasswordRequest request) {
        userService.completePasswordReset(request.token(), request.newPassword());
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/cleanup-tokens")
    @RolesAllowed("OWNER")
    public Response cleanupExpiredTokens() {
        int deletedCount = authTokenService.deleteExpiredAuthTokens();
        return Response.ok(Map.of("deletedTokens", deletedCount)).build(); // 200 OK
    }
}