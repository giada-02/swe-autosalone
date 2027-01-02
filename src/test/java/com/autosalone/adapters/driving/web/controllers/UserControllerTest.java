package com.autosalone.adapters.driving.web.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

import com.autosalone.adapters.driving.web.dtos.requests.PasswordUpdateRequest;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.ports.driving.auth_token.ForManagingAuthTokens;
import com.autosalone.application.services.UserService;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userManager;

    @Mock
    private ForManagingAuthTokens authTokenManager;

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
        verify(userManager).updatePassword(userId, "currentPassword", "newPassword");
    }

    @Test
    void updatePassword_WhenAccessingAnotherProfile_ThrowsForbiddenException() {
        UUID anotherCustomerId = UUID.randomUUID();
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(userId.toString());
        PasswordUpdateRequest request = new PasswordUpdateRequest("currentPassword", "newPassword");

        assertThrows(ForbiddenException.class, () -> userController.updatePassword(anotherCustomerId, request));

        verify(userManager, never()).updatePassword(userId, "currentPassword", "newPassword");
    }

    @Test
    void deactivateUser_Returns204NoContent() {
        Response response = userController.deactivateUser(userId);

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body
        verify(userManager).deactivateUser(userId);
    }

    @Test
    void sendRegistrationInvite_Returns204NoContent() {
        Response response = userController.sendRegistrationInvite(userId);

        assertEquals(204, response.getStatus());
        assertNull(response.getEntity()); // no body
        verify(authTokenManager).sendRegistrationToken(userId);
    }
}