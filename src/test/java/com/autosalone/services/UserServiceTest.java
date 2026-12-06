package com.autosalone.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.exceptions.UnauthorizedException;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Owner;
import com.autosalone.domain.models.User;
import com.autosalone.repositories.UserRepository;

import jakarta.security.enterprise.identitystore.PasswordHash;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Spy
    private Clock clock = Clock.fixed(NOW, ClockProducer.TIME_ZONE_ID);

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthTokenService authTokenService;

    @Mock
    private PasswordHash passwordHash;

    @InjectMocks
    private UserService userService;

    private UUID userId;
    private User mockUser;
    private String email;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        email = "test@autosalone.com";
        mockUser = mock(User.class);
    }

    // read

    @Test
    void getUserById_Success() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
        User result = userService.getUserById(userId);
        assertNotNull(result);
        assertEquals(mockUser, result);
    }

    @Test
    void getUserById_NotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> {
            userService.getUserById(userId);
        });
    }

    @Test
    void getUserByEmail_Success() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        User result = userService.getUserByEmail(email);
        assertNotNull(result);
        assertEquals(mockUser, result);
    }

    @Test
    void getUserByEmail_NotFound() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> {
            userService.getUserByEmail(email);
        });
    }

    // write

    @Test
    void updatePassword_Success() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
        when(mockUser.getPassword()).thenReturn("hashed_current_password");

        when(passwordHash.verify(any(char[].class), eq("hashed_current_password"))).thenReturn(true);
        when(passwordHash.generate(any(char[].class))).thenReturn("hashed_new_password");

        userService.updatePassword(userId, "current_password", "new_password");

        verify(mockUser).setPassword("hashed_new_password");
        verify(mockUser).invalidateTokens(NOW);
        verify(userRepository).save(mockUser);
    }

    @Test
    void updatePassword_WrongCurrentPassword_ThrowsForbiddenException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
        when(mockUser.getPassword()).thenReturn("hashed_current_password");

        when(passwordHash.verify(any(char[].class), eq("hashed_current_password"))).thenReturn(false);

        assertThrows(
                ForbiddenException.class,
                () -> userService.updatePassword(userId, "wrong_password", "new_password"));

        verify(mockUser, never()).setPassword(anyString());
        verify(mockUser, never()).invalidateTokens(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void activateUser_Success() {
        String rawPassword = "password";
        String hashedPassword = "hashed_password";

        when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
        when(passwordHash.generate(any())).thenReturn(hashedPassword);

        userService.activateUser(userId, rawPassword);

        verify(mockUser).setPassword(hashedPassword);
        verify(mockUser).activate();
        verify(userRepository).save(mockUser);
    }

    @Test
    void activateUser_WhenAlreadyActive_ThrowsException() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
        when(mockUser.getPassword()).thenReturn("existing_hashed_password");

        assertThrows(IllegalStateException.class, () -> {
            userService.activateUser(userId, "password");
        });

        verify(userRepository, never()).save(any());
    }

    @Test
    void deactivateUser_Customer_Success() {
        Customer mockCustomer = mock(Customer.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockCustomer));

        userService.deactivateUser(userId);

        verify(mockCustomer).deactivate();
        verify(mockCustomer).invalidateTokens(NOW);
        verify(userRepository).save(mockCustomer);
        verify(userRepository, never()).countActiveOwners();
    }

    @Test
    void deactivateUser_LastActiveOwner_ThrowsException() {
        Owner mockOwner = mock(Owner.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockOwner));
        when(mockOwner.isActive()).thenReturn(true);
        when(userRepository.countActiveOwners()).thenReturn(1l);

        assertThrows(IllegalStateException.class, () -> userService.deactivateUser(userId));

        verify(mockOwner, never()).deactivate();
        verify(mockOwner, never()).invalidateTokens(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deactivateUser_OwnerWithOtherActiveOwners_Success() {
        Owner mockOwner = mock(Owner.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockOwner));
        when(mockOwner.isActive()).thenReturn(true);
        when(userRepository.countActiveOwners()).thenReturn(2l);

        userService.deactivateUser(userId);

        verify(mockOwner).deactivate();
        verify(userRepository).save(mockOwner);
    }

    @Test
    void deactivateUser_InactiveOwner_SkipsLastOwnerCheck() {
        Owner mockOwner = mock(Owner.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockOwner));
        when(mockOwner.isActive()).thenReturn(false);

        userService.deactivateUser(userId);

        verify(userRepository, never()).countActiveOwners();
        verify(mockOwner).deactivate();
        verify(userRepository).save(mockOwner);
    }

    // security

    @Test
    void verifyPassword_Success() {
        String rawPassword = "password";
        String hashedPassword = "hashed_password";

        when(passwordHash.verify(any(), eq(hashedPassword))).thenReturn(true);

        boolean isCorrect = userService.verifyPassword(rawPassword, hashedPassword);

        assertTrue(isCorrect);
    }

    @Test
    void login_Success() {
        String rawPassword = "password";
        String hashedPassword = "hashed_password";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.isActive()).thenReturn(true);
        when(mockUser.getPassword()).thenReturn(hashedPassword);
        when(passwordHash.verify(any(), eq(hashedPassword))).thenReturn(true);

        User loggedUser = userService.login(email, rawPassword);

        assertNotNull(loggedUser);
        assertEquals(mockUser, loggedUser);
    }

    @Test
    void login_WhenUserNotFound_ThrowsUnauthorizedException() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        UnauthorizedException exception = assertThrows(UnauthorizedException.class, () -> {
            userService.login(email, "password");
        });

        assertEquals("Invalid credentials", exception.getMessage());
    }

    @Test
    void login_WhenPasswordMissing_ThrowsUnauthorizedException() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.getPassword()).thenReturn(null);

        UnauthorizedException exception = assertThrows(UnauthorizedException.class, () -> {
            userService.login(email, "password");
        });

        assertEquals("Invalid credentials", exception.getMessage());
    }

    @Test
    void login_WhenPasswordIsWrong_ThrowsUnauthorizedException() {
        String rawPassword = "wrong_password";
        String hashedPassword = "hashed_password";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.getPassword()).thenReturn(hashedPassword);

        when(passwordHash.verify(any(char[].class), eq(hashedPassword))).thenReturn(false);

        UnauthorizedException exception = assertThrows(UnauthorizedException.class, () -> {
            userService.login(email, rawPassword);
        });

        assertEquals("Invalid credentials", exception.getMessage());
    }

    @Test
    void login_WhenUserNotActive_ThrowsUnauthorizedException() {
        String rawPassword = "password";
        String hashedPassword = "hashed_password";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(mockUser));
        when(mockUser.isActive()).thenReturn(false);
        when(mockUser.getPassword()).thenReturn(hashedPassword);
        when(passwordHash.verify(any(), eq(hashedPassword))).thenReturn(true);

        assertThrows(ForbiddenException.class, () -> {
            userService.login(email, rawPassword);
        });
    }

    @Test
    void completeRegistration_Success() {
        String tokenString = "valid_token";
        when(mockUser.getId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));

        AuthToken mockToken = mock(AuthToken.class);
        when(mockToken.getUser()).thenReturn(mockUser);

        when(authTokenService.validateToken(tokenString, TokenType.REGISTRATION)).thenReturn(mockToken);
        when(passwordHash.generate(any(char[].class))).thenReturn("hashed_password!");

        userService.completeRegistration(tokenString, "new_password");

        verify(authTokenService).validateToken(tokenString, TokenType.REGISTRATION);
        verify(mockUser).setPassword(anyString());
        verify(mockUser).activate();
        verify(userRepository).save(mockUser);
        verify(authTokenService).deleteToken(mockToken);
    }

    @Test
    void completePasswordReset_Success() {
        String tokenString = "valid_token";

        AuthToken mockToken = mock(AuthToken.class);
        when(mockToken.getUser()).thenReturn(mockUser);

        when(authTokenService.validateToken(tokenString, TokenType.PASSWORD_RESET)).thenReturn(mockToken);
        when(passwordHash.generate(any(char[].class))).thenReturn("hashed_password");

        userService.completePasswordReset(tokenString, "new_password");

        verify(authTokenService).validateToken(tokenString, TokenType.PASSWORD_RESET);
        verify(mockUser).setPassword(anyString());
        verify(mockUser).invalidateTokens(NOW);
        verify(userRepository).save(mockUser);
        verify(authTokenService).deleteToken(mockToken);
    }
}