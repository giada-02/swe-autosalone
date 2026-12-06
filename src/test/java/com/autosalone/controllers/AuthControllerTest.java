package com.autosalone.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.in.dtos.auth.ForgotPasswordRequest;
import com.autosalone.adapters.in.dtos.auth.LoginRequest;
import com.autosalone.adapters.in.dtos.auth.ResetPasswordRequest;
import com.autosalone.adapters.in.dtos.auth.SignUpRequest;
import com.autosalone.adapters.in.dtos.auth.TokenResponse;
import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.services.AuthTokenService;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;
import com.autosalone.services.EmailService;
import com.autosalone.services.JwtService;
import com.autosalone.services.UserService;

import jakarta.ws.rs.core.Response;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private AuthTokenService authTokenService;

    @Mock
    private JwtService jwtService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private AuthController authController;

    private User mockUser;

    @BeforeEach
    void setUp() {
        this.mockUser = mock(User.class);
    }

    @Test
    void login_WithValidCredentials_Success() {
        LoginRequest request = new LoginRequest("test@email.com", "password123");
        String expectedToken = "mock.jwt.token.string";

        when(userService.login(request.email(), request.password())).thenReturn(mockUser);
        when(jwtService.generateToken(mockUser)).thenReturn(expectedToken);

        Response response = authController.login(request);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());

        assertInstanceOf(TokenResponse.class, response.getEntity());
        TokenResponse tokenResponse = (TokenResponse) response.getEntity();
        assertEquals(expectedToken, tokenResponse.token());

        verify(userService).login("test@email.com", "password123");
        verify(jwtService).generateToken(mockUser);
    }

    @Test
    void signUp_withValidToken_Success() {
        SignUpRequest request = new SignUpRequest("valid_token", "new_password");

        Response response = authController.signUp(request);

        assertEquals(204, response.getStatus());
        verify(userService).completeRegistration("valid_token", "new_password");
    }

    @Test
    void forgotPassword_Success() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("test@email.com");
        AuthToken token = new AuthToken("reset_token", mockUser, TokenType.PASSWORD_RESET, null);

        when(userService.getUserByEmail(request.email())).thenReturn(mockUser);
        when(authTokenService.createPasswordResetToken(mockUser)).thenReturn(token);
        when(mockUser.getEmail()).thenReturn(request.email());

        Response response = authController.forgotPassword(request);

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body

        verify(authTokenService).createPasswordResetToken(mockUser);
        verify(emailService).sendPasswordReset("test@email.com", "reset_token");
    }

    @Test
    void forgotPassword_UserNotFound_SilentlyIgnored() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("fake@email.com");

        when(userService.getUserByEmail(request.email()))
                .thenThrow(new ResourceNotFoundException("User not found"));

        Response response = authController.forgotPassword(request);

        assertEquals(204, response.getStatus());
        verify(authTokenService, never()).createPasswordResetToken(any());
        verify(emailService, never()).sendPasswordReset(anyString(), anyString());
    }

    @Test
    void forgotPassword_CooldownActive_SilentlyIgnored() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("test@example.com");

        when(userService.getUserByEmail(request.email())).thenReturn(mockUser);

        when(authTokenService.createPasswordResetToken(mockUser)).thenReturn(null);

        Response response = authController.forgotPassword(request);

        assertEquals(204, response.getStatus());
        verify(emailService, never()).sendPasswordReset(anyString(), anyString());
    }

    @Test
    void resetPassword_WithValidToken_Success() {
        ResetPasswordRequest request = new ResetPasswordRequest("reset_token", "new_password");

        Response response = authController.resetPassword(request);

        assertEquals(204, response.getStatus());
        verify(userService).completePasswordReset("reset_token", "new_password");
    }

    @Test
    void cleanupExpiredTokens_Returns200() {
        Response response = authController.cleanupExpiredTokens();

        assertEquals(200, response.getStatus());
        verify(authTokenService).deleteExpiredAuthTokens();
    }
}
