package com.autosalone.adapters.driving.web.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.ForgotPasswordRequest;
import com.autosalone.adapters.driving.web.dtos.requests.LoginRequest;
import com.autosalone.adapters.driving.web.dtos.requests.ResetPasswordRequest;
import com.autosalone.adapters.driving.web.dtos.requests.SignUpRequest;
import com.autosalone.adapters.driving.web.dtos.responses.TokenResponse;
import com.autosalone.adapters.driving.web.security.JwtTokenProvider;
import com.autosalone.application.ports.driving.auth_token.ForManagingAuthTokens;
import com.autosalone.application.ports.driving.user.ForManagingUsers;
import com.autosalone.domain.models.User;

import jakarta.ws.rs.core.Response;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private ForManagingUsers userManager;

    @Mock
    private ForManagingAuthTokens authTokenManager;

    @Mock
    private JwtTokenProvider jwtService;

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

        when(userManager.login(request.email(), request.password())).thenReturn(mockUser);
        when(jwtService.generateToken(mockUser)).thenReturn(expectedToken);

        Response response = authController.login(request);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());

        assertInstanceOf(TokenResponse.class, response.getEntity());
        TokenResponse tokenResponse = (TokenResponse) response.getEntity();
        assertEquals(expectedToken, tokenResponse.token());

        verify(userManager).login("test@email.com", "password123");
        verify(jwtService).generateToken(mockUser);
    }

    @Test
    void signUp_withValidToken_Success() {
        SignUpRequest request = new SignUpRequest("valid_token", "new_password");

        Response response = authController.signUp(request);

        assertEquals(204, response.getStatus());
        verify(userManager).completeRegistration("valid_token", "new_password");
    }

    @Test
    void forgotPassword_Success() {
        String email = "test@email.com";

        Response response = authController.forgotPassword(new ForgotPasswordRequest(email));

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body
        verify(authTokenManager).sendPasswordResetToken(email);
    }

    @Test
    void resetPassword_WithValidToken_Success() {
        ResetPasswordRequest request = new ResetPasswordRequest("reset_token", "new_password");

        Response response = authController.resetPassword(request);

        assertEquals(204, response.getStatus());
        verify(userManager).completePasswordReset("reset_token", "new_password");
    }

    @Test
    void cleanupExpiredTokens_Returns200() {
        Response response = authController.cleanupExpiredTokens();

        assertEquals(200, response.getStatus());
        verify(authTokenManager).deleteExpiredAuthTokens();
    }
}
