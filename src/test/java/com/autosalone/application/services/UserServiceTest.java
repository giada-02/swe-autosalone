package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.exceptions.UnauthorizedException;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForHashingPasswords;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.domain.models.AuthToken;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Owner;
import com.autosalone.domain.models.User;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Mock
    private ForGettingCurrentTime timeProvider;

    @Mock
    private ForStoringUsers userRepository;

    @Mock
    private ForStoringAuthTokens authTokenRepository;

    @Mock
    private ForHashingPasswords passwordHasher;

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
        when(userRepository.getUserById(userId)).thenReturn(mockUser);
        User result = userService.getUserById(userId);
        assertNotNull(result);
        assertEquals(mockUser, result);
    }

    @Test
    void getUserByEmail_Success() {
        when(userRepository.getUserByEmail(email)).thenReturn(mockUser);
        User result = userService.getUserByEmail(email);
        assertNotNull(result);
        assertEquals(mockUser, result);
    }

    // write

    @Test
    void updatePassword_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        when(userRepository.getUserById(userId)).thenReturn(mockUser);
        when(mockUser.getPassword()).thenReturn("hashed_current_password");

        when(passwordHasher.verify(any(char[].class), eq("hashed_current_password"))).thenReturn(true);
        when(passwordHasher.generate(any(char[].class))).thenReturn("hashed_new_password");

        userService.updatePassword(userId, "current_password", "new_password");

        verify(mockUser).setPassword("hashed_new_password");
        verify(mockUser).invalidateTokens(NOW);
        verify(userRepository).save(mockUser);
    }

    @Test
    void updatePassword_WrongCurrentPassword_ThrowsForbiddenException() {
        when(timeProvider.now()).thenReturn(NOW);
        when(userRepository.getUserById(userId)).thenReturn(mockUser);
        when(mockUser.getPassword()).thenReturn("hashed_current_password");

        when(passwordHasher.verify(any(char[].class), eq("hashed_current_password"))).thenReturn(false);

        assertThrows(
                ForbiddenException.class,
                () -> userService.updatePassword(userId, "wrong_password", "new_password"));

        verify(mockUser, never()).setPassword(anyString());
        verify(mockUser, never()).invalidateTokens(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deactivateUser_Customer_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        Customer mockCustomer = mock(Customer.class);
        when(userRepository.getUserById(userId)).thenReturn(mockCustomer);

        userService.deactivateUser(userId);

        verify(mockCustomer).deactivate();
        verify(mockCustomer).invalidateTokens(NOW);
        verify(userRepository).save(mockCustomer);
        verify(userRepository, never()).countActiveOwners();
    }

    @Test
    void deactivateUser_LastActiveOwner_ThrowsException() {
        when(timeProvider.now()).thenReturn(NOW);
        Owner mockOwner = mock(Owner.class);
        when(userRepository.getUserById(userId)).thenReturn(mockOwner);
        when(mockOwner.isActive()).thenReturn(true);
        when(userRepository.countActiveOwners()).thenReturn(1l);

        assertThrows(IllegalStateException.class, () -> userService.deactivateUser(userId));

        verify(mockOwner, never()).deactivate();
        verify(mockOwner, never()).invalidateTokens(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deactivateUser_OwnerWithOtherActiveOwners_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        Owner mockOwner = mock(Owner.class);
        when(userRepository.getUserById(userId)).thenReturn(mockOwner);
        when(mockOwner.isActive()).thenReturn(true);
        when(userRepository.countActiveOwners()).thenReturn(2l);

        userService.deactivateUser(userId);

        verify(mockOwner).deactivate();
        verify(userRepository).save(mockOwner);
    }

    @Test
    void deactivateUser_InactiveOwner_SkipsLastOwnerCheck() {
        when(timeProvider.now()).thenReturn(NOW);
        Owner mockOwner = mock(Owner.class);
        when(userRepository.getUserById(userId)).thenReturn(mockOwner);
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

        when(passwordHasher.verify(any(), eq(hashedPassword))).thenReturn(true);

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
        when(passwordHasher.verify(any(), eq(hashedPassword))).thenReturn(true);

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

        when(passwordHasher.verify(any(char[].class), eq(hashedPassword))).thenReturn(false);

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
        when(passwordHasher.verify(any(), eq(hashedPassword))).thenReturn(true);

        assertThrows(ForbiddenException.class, () -> {
            userService.login(email, rawPassword);
        });
    }

    @Test
    void completeRegistration_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        String tokenString = "valid_token";
        AuthToken mockToken = mock(AuthToken.class);
        when(authTokenRepository.getToken(tokenString)).thenReturn(mockToken);
        when(mockToken.getUser()).thenReturn(mockUser);
        when(mockToken.getUser().getId()).thenReturn(userId);
        when(userRepository.getUserById(userId)).thenReturn(mockUser);
        when(mockUser.getPassword()).thenReturn(null);
        when(passwordHasher.generate(any(char[].class))).thenReturn("hashed_password!");

        userService.completeRegistration(tokenString, "new_password");

        verify(mockUser).setPassword(anyString());
        verify(mockUser).activate();
        verify(userRepository).save(mockUser);
        verify(authTokenRepository).delete(mockToken);
    }

    @Test
    void completePasswordReset_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        String tokenString = "valid_token";
        AuthToken mockToken = mock(AuthToken.class);
        when(authTokenRepository.getToken(tokenString)).thenReturn(mockToken);
        when(mockToken.getUser()).thenReturn(mockUser);
        when(passwordHasher.generate(any(char[].class))).thenReturn("hashed_password");

        userService.completePasswordReset(tokenString, "new_password");

        verify(mockUser).setPassword(anyString());
        verify(mockUser).invalidateTokens(NOW);
        verify(userRepository).save(mockUser);
        verify(authTokenRepository).delete(mockToken);
    }
}