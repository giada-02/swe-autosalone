package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.OwnerRequest;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringAuthTokens;
import com.autosalone.application.ports.driven.ForStoringOwners;
import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.domain.enums.TokenType;
import com.autosalone.domain.models.Owner;

@ExtendWith(MockitoExtension.class)
class OwnerServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Mock
    private ForGettingCurrentTime timeProvider;

    @Mock
    private ForStoringOwners ownerRepository;

    @Mock
    private ForStoringUsers userRepository;

    @Mock
    private ForStoringAuthTokens authTokenRepository;

    @InjectMocks
    private OwnerService ownerService;

    private UUID ownerId;
    private Owner mockOwner;
    private OwnerRequest ownerRequest;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        mockOwner = mock(Owner.class);

        ownerRequest = new OwnerRequest(
                "Mario",
                "Rossi",
                "3331234567",
                "mario.rossi@example.com");
    }

    // read

    @Test
    void getOwnerById_Success() {
        when(timeProvider.now()).thenReturn(NOW);
        when(ownerRepository.getOwnerById(ownerId)).thenReturn(mockOwner);
        when(authTokenRepository.hasValidToken(mockOwner, TokenType.REGISTRATION, NOW)).thenReturn(true);
        UserOutput<Owner> output = ownerService.getOwnerById(ownerId);
        assertNotNull(output);
        assertEquals(mockOwner, output.user());
        assertEquals(true, output.hasActiveInvitation());
    }

    @Test
    void getOwners_Success() {
        when(ownerRepository.findOwners(true)).thenReturn(List.of(mockOwner));
        when(mockOwner.getId()).thenReturn(ownerId);

        List<Owner> owners = ownerService.getOwners(true);

        assertEquals(1, owners.size());
        assertEquals(ownerId, owners.get(0).getId());
        verify(ownerRepository).findOwners(true);
    }

    // write

    @Test
    void addOwner_Success() {
        when(userRepository.findByEmail(ownerRequest.email())).thenReturn(Optional.empty());

        UserOutput<Owner> output = ownerService.addOwner(ownerRequest.toInput());

        assertNotNull(output);
        assertFalse(output.hasActiveInvitation());
        verify(ownerRepository).save(any(Owner.class));
    }

    @Test
    void addOwner_WhenEmailAlreadyInUse_ThrowsException() {
        when(userRepository.findByEmail(ownerRequest.email())).thenReturn(Optional.of(mockOwner));

        assertThrows(IllegalStateException.class, () -> {
            ownerService.addOwner(ownerRequest.toInput());
        });

        verify(ownerRepository, never()).save(any());
    }

    @Test
    void updateOwner_Success_SameEmail() {
        when(timeProvider.now()).thenReturn(NOW);
        when(ownerRepository.getOwnerById(ownerId)).thenReturn(mockOwner);
        when(mockOwner.hasSameEmail(ownerRequest.email())).thenReturn(true);

        assertDoesNotThrow(() -> ownerService.updateOwner(ownerId, ownerRequest.toInput()));

        verify(userRepository, never()).findByEmail(anyString());

        verify(mockOwner).setFirstName("Mario");
        verify(mockOwner).setLastName("Rossi");
        verify(ownerRepository).save(mockOwner);
    }

    @Test
    void updateOwner_Success_DifferentEmail() {
        when(timeProvider.now()).thenReturn(NOW);
        when(ownerRepository.getOwnerById(ownerId)).thenReturn(mockOwner);

        when(userRepository.findByEmail(ownerRequest.email())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> ownerService.updateOwner(ownerId, ownerRequest.toInput()));

        verify(userRepository).findByEmail(ownerRequest.email());

        verify(mockOwner).setEmail(ownerRequest.email());
        verify(ownerRepository).save(mockOwner);
    }

    @Test
    void updateOwner_WhenDifferentEmailAlreadyInUse_ThrowsException() {
        when(timeProvider.now()).thenReturn(NOW);
        when(ownerRepository.getOwnerById(ownerId)).thenReturn(mockOwner);
        when(mockOwner.hasSameEmail(ownerRequest.email())).thenReturn(false);

        Owner anotherOwner = mock(Owner.class);
        when(userRepository.findByEmail(ownerRequest.email())).thenReturn(Optional.of(anotherOwner));

        assertThrows(IllegalStateException.class, () -> {
            ownerService.updateOwner(ownerId, ownerRequest.toInput());
        });
        verify(ownerRepository, never()).save(any());
    }

    @Test
    void updateOwner_WhenNullEmailForActiveOwner_ThrowsException() {
        when(timeProvider.now()).thenReturn(NOW);
        when(ownerRepository.getOwnerById(ownerId)).thenReturn(mockOwner);
        when(mockOwner.isActive()).thenReturn(true);
        ownerRequest = new OwnerRequest(
                "Mario",
                "Rossi",
                "3331234567",
                null);

        assertThrows(IllegalStateException.class, () -> {
            ownerService.updateOwner(ownerId, ownerRequest.toInput());
        });

        verify(ownerRepository, never()).save(any());
    }
}