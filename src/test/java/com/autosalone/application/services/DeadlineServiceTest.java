package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.DeadlineRequest;
import com.autosalone.application.outputs.DeadlineCompletionResult;
import com.autosalone.application.outputs.DeadlineOutput;
import com.autosalone.application.ports.driven.ForGettingCurrentTime;
import com.autosalone.application.ports.driven.ForStoringDeadlines;
import com.autosalone.application.ports.driven.ForStoringOwners;
import com.autosalone.domain.models.Deadline;

@ExtendWith(MockitoExtension.class)
class DeadlineServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Mock
    private ForGettingCurrentTime timeProvider;

    @Mock
    private ForStoringDeadlines deadlineRepository;

    @Mock
    private ForStoringOwners ownerRepository;

    @InjectMocks
    private DeadlineService deadlineService;

    private UUID vehicleId;
    private UUID deadlineId;
    private Deadline mockDeadline;

    @BeforeEach
    void setUp() {
        vehicleId = UUID.randomUUID();
        deadlineId = UUID.randomUUID();
        mockDeadline = mock(Deadline.class);
    }

    // read

    @Test
    void getDeadlineById_Success() {
        when(deadlineRepository.getDeadlineById(deadlineId)).thenReturn(mockDeadline);
        Deadline deadline = deadlineService.getDeadlineById(deadlineId);
        assertNotNull(deadline);
    }

    @Test
    void getDeadlinesByVehicleId_Completed_AsOwner_SeesNotes() {
        UUID currentUserId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();

        when(deadlineRepository.findHistoryByVehicleId(vehicleId)).thenReturn(List.of(mockDeadline));
        when(mockDeadline.getUpdatedBy()).thenReturn(authorId);
        when(mockDeadline.getNotes()).thenReturn("Note interne");
        when(ownerRepository.filterOwnerIds(Set.of(authorId))).thenReturn(Set.of(authorId));

        List<DeadlineOutput> responses = deadlineService.getDeadlinesByVehicleId(vehicleId, true, currentUserId,
                true);

        assertEquals(1, responses.size());
        assertEquals("Note interne", responses.get(0).deadline().getNotes(),
                "The owner can read notes written by other owners");
        verify(deadlineRepository).findHistoryByVehicleId(vehicleId);
        verify(deadlineRepository, never()).findPendingByVehicleId(any());
    }

    @Test
    void getDeadlinesByVehicleId_Pending_AsCustomer_HiddenNotes() {
        UUID currentUserId = UUID.randomUUID();
        UUID anotherUserId = UUID.randomUUID();

        when(deadlineRepository.findPendingByVehicleId(vehicleId)).thenReturn(List.of(mockDeadline));
        when(mockDeadline.getUpdatedBy()).thenReturn(anotherUserId);

        List<DeadlineOutput> responses = deadlineService.getDeadlinesByVehicleId(vehicleId, false, currentUserId,
                false);

        assertEquals(1, responses.size());
        assertNull(responses.get(0).deadline().getNotes(), "The customer cannot read notes written by others");
        verify(deadlineRepository).findPendingByVehicleId(vehicleId);
        verify(deadlineRepository, never()).findHistoryByVehicleId(any());
    }

    @Test
    void getUrgentDeadlines_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        LocalDate upToDate = TODAY.plusDays(7);
        when(deadlineRepository.findUrgentDeadlines(upToDate)).thenReturn(List.of(mockDeadline));

        List<Deadline> deadlines = deadlineService.getUrgentDeadlines(upToDate);

        assertEquals(1, deadlines.size());
        verify(deadlineRepository).findUrgentDeadlines(upToDate);
    }

    @Test
    void getUrgentDeadlines_WithNullDate_UsesDefaultTo30Days_Success() {
        when(timeProvider.today()).thenReturn(TODAY);
        when(deadlineRepository.findUrgentDeadlines(TODAY.plusDays(30))).thenReturn(List.of(mockDeadline));

        List<Deadline> deadlines = deadlineService.getUrgentDeadlines(null);

        assertEquals(1, deadlines.size());
        verify(deadlineRepository).findUrgentDeadlines(TODAY.plusDays(30));
    }

    // write

    @Test
    void completeDeadline_NoRecurrence_SavesOnlyCurrent() {
        when(deadlineRepository.getDeadlineById(deadlineId)).thenReturn(mockDeadline);
        when(mockDeadline.complete(TODAY, "Tagliando completato")).thenReturn(null);

        DeadlineCompletionResult result = deadlineService.completeDeadline(deadlineId, TODAY,
                "Tagliando completato");

        verify(deadlineRepository).save(mockDeadline);
        assertNotNull(result.completedDeadline());
        assertNull(result.nextDeadline());
    }

    @Test
    void completeDeadline_WithRecurrence_SavesBoth() {
        when(deadlineRepository.getDeadlineById(deadlineId)).thenReturn(mockDeadline);
        Deadline mockNextRecurrence = mock(Deadline.class);
        when(mockDeadline.complete(TODAY, "Revisione fatta")).thenReturn(mockNextRecurrence);

        DeadlineCompletionResult result = deadlineService.completeDeadline(deadlineId, TODAY,
                "Revisione fatta");

        verify(deadlineRepository).save(mockDeadline);
        verify(deadlineRepository).save(mockNextRecurrence);
        assertNotNull(result.completedDeadline());
        assertNotNull(result.nextDeadline());
    }

    @Test
    void updateDeadline_Success() {
        when(deadlineRepository.getDeadlineById(deadlineId)).thenReturn(mockDeadline);

        DeadlineRequest request = new DeadlineRequest(
                "Bollo",
                TODAY.plusMonths(1),
                Period.ofYears(1),
                false);

        Deadline deadline = assertDoesNotThrow(
                () -> deadlineService.updateDeadline(deadlineId, request.toDeadlineInput()));

        verify(mockDeadline).setReason("Bollo");
        verify(mockDeadline).setDueDate(request.dueDate());
        verify(mockDeadline).setRecurrence(Period.ofYears(1));
        verify(mockDeadline).setRecalculateFromCompletion(false);

        assertNotNull(deadline);
        verify(deadlineRepository).save(mockDeadline);
    }

    @Test
    void deleteDeadline_Success() {
        when(deadlineRepository.getDeadlineById(deadlineId)).thenReturn(mockDeadline);
        deadlineService.deleteDeadline(deadlineId);
        verify(deadlineRepository).delete(mockDeadline);
    }
}