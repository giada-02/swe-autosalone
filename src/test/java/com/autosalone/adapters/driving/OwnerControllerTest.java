package com.autosalone.adapters.driving;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.dtos.requests.OwnerRequest;
import com.autosalone.adapters.driving.dtos.responses.OwnerListResponse;
import com.autosalone.adapters.driving.dtos.responses.OwnerResponse;
import com.autosalone.application.outputs.UserOutput;
import com.autosalone.application.ports.driving.owner.ForGettingOwners;
import com.autosalone.application.ports.driving.owner.ForManagingOwners;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.models.Owner;

import jakarta.ws.rs.core.Response;

@ExtendWith(MockitoExtension.class)
class OwnerControllerTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Spy
    private Clock clock = Clock.fixed(NOW, ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForGettingOwners ownerQueries;

    @Mock
    private ForManagingOwners ownerManager;

    @InjectMocks
    private OwnerController ownerController;

    private UUID ownerId;
    private Owner mockOwner;
    private UserOutput<Owner> mockOwnerOutput;

    private OwnerRequest ownerRequest;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        mockOwner = mock(Owner.class);
        mockOwnerOutput = new UserOutput<>(mockOwner, true);

        ownerRequest = new OwnerRequest("Mario", "Rossi", "12345", "test@test.com");
    }

    @Test
    void getOwners_Returns200AndList() {
        when(ownerQueries.getOwners(true)).thenReturn(List.of(mockOwner));

        Response response = ownerController.getOwners(true);

        assertEquals(200, response.getStatus());
        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(OwnerListResponse.class, body.get(0));
        verify(ownerQueries).getOwners(true);
    }

    @Test
    void getOwnerById_Returns200() {
        when(ownerQueries.getOwnerById(ownerId, NOW)).thenReturn(mockOwnerOutput);

        Response response = ownerController.getOwnerById(ownerId);

        assertEquals(200, response.getStatus());
    }

    @Test
    void addOwner_Returns201AndLocationHeader() {
        when(mockOwner.getId()).thenReturn(ownerId);
        when(ownerManager.addOwner(ownerRequest.toInput())).thenReturn(mockOwnerOutput);

        Response response = ownerController.addOwner(ownerRequest);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/owners/" + ownerId));
        assertInstanceOf(OwnerResponse.class, response.getEntity());
        verify(ownerManager).addOwner(ownerRequest.toInput());
    }

    @Test
    void updateOwner_Returns200AndOwner() {
        when(ownerManager.updateOwner(ownerId, ownerRequest.toInput(), NOW)).thenReturn(mockOwnerOutput);

        Response response = ownerController.updateOwner(ownerId, ownerRequest);

        assertEquals(200, response.getStatus());
        assertInstanceOf(OwnerResponse.class, response.getEntity());
        verify(ownerManager).updateOwner(ownerId, ownerRequest.toInput(), NOW);
    }
}