package com.autosalone.adapters.driving;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

import com.autosalone.adapters.driving.dtos.auth.ForgotPasswordRequest;
import com.autosalone.adapters.driving.dtos.auth.LoginRequest;
import com.autosalone.adapters.driving.dtos.auth.ResetPasswordRequest;
import com.autosalone.adapters.driving.dtos.auth.SignUpRequest;
import com.autosalone.adapters.driving.dtos.auth.TokenResponse;
import com.autosalone.adapters.driving.security.JwtTokenProvider;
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
    Clock clock;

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
        Instant now = Instant.now(clock);
        userManager.completeRegistration(request.token(), request.newPassword(), now);
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/forgot-password")
    @PermitAll
    public Response forgotPassword(@Valid ForgotPasswordRequest request) {
        Instant now = Instant.now(clock);
        authTokenManager.sendPasswordResetToken(request.email(), now);
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/reset-password")
    @PermitAll
    public Response resetPassword(@Valid ResetPasswordRequest request) {
        Instant now = Instant.now(clock);
        userManager.completePasswordReset(request.token(), request.newPassword(), now);
        return Response.noContent().build(); // 204 No Content
    }

    @POST
    @Path("/cleanup-tokens")
    @RolesAllowed("OWNER")
    public Response cleanupExpiredTokens() {
        Instant now = Instant.now(clock);
        int deletedCount = authTokenManager.deleteExpiredAuthTokens(now);
        return Response.ok(Map.of("deletedTokens", deletedCount)).build(); // 200 OK
    }
}