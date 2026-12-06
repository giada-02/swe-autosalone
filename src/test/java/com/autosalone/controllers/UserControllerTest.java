package com.autosalone.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.in.dtos.requests.PasswordUpdateRequest;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.services.AuthTokenService;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.User;
import com.autosalone.services.EmailService;
import com.autosalone.services.UserService;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private AuthTokenService authTokenService;

    @Mock
    private EmailService emailService;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Principal principal;

    @InjectMocks
    private UserController userController;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    @Test
    void updatePassword_Returns204NoContent() {
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(userId.toString());
        PasswordUpdateRequest request = new PasswordUpdateRequest("currentPassword", "newPassword");

        Response response = userController.updatePassword(userId, request);

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body
        verify(userService).updatePassword(userId, "currentPassword", "newPassword");
    }

    @Test
    void updatePassword_WhenAccessingAnotherProfile_ThrowsForbiddenException() {
        UUID anotherCustomerId = UUID.randomUUID();
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(userId.toString());
        PasswordUpdateRequest request = new PasswordUpdateRequest("currentPassword", "newPassword");

        assertThrows(ForbiddenException.class, () -> userController.updatePassword(anotherCustomerId, request));

        verify(userService, never()).updatePassword(userId, "currentPassword", "newPassword");
    }

    @Test
    void deactivateUser_Returns204NoContent() {
        Response response = userController.deactivateUser(userId);

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body
        verify(userService).deactivateUser(userId);
    }

    @Test
    void sendRegistrationInvite_Returns204NoContent() {
        User mockUser = mock(User.class);
        when(mockUser.getEmail()).thenReturn("test@email.com");

        AuthToken token = new AuthToken("token_123", mockUser, TokenType.REGISTRATION, null);

        when(userService.getUserById(userId)).thenReturn(mockUser);
        when(authTokenService.createRegistrationToken(mockUser)).thenReturn(token);

        Response response = userController.sendRegistrationInvite(userId);

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body

        verify(userService).getUserById(userId);
        verify(authTokenService).createRegistrationToken(mockUser);
        verify(emailService).sendRegistrationInvite("test@email.com", "token_123");
    }
}