package com.autosalone.adapters.driving.schedulers;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.services.AuthTokenService;
import com.autosalone.config.ClockProducer;

import jakarta.enterprise.context.ContextNotActiveException;

@ExtendWith(MockitoExtension.class)
class AuthTokenExpirationSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-09-15T10:00:00Z");

    @Spy
    private Clock clock = Clock.fixed(NOW, ClockProducer.TIME_ZONE_ID);

    @Mock
    private AuthTokenService authTokenService;

    @InjectMocks
    private AuthTokenExpirationScheduler scheduler;

    @Test
    void deleteExpiredAuthTokens_CallsServiceMethod() {
        scheduler.deleteExpiredAuthTokens(null);
        verify(authTokenService).deleteExpiredAuthTokens(NOW);
    }

    @Test
    void deleteExpiredAuthTokens_ContextNotActiveException_ThrowsException() {
        when(authTokenService.deleteExpiredAuthTokens(NOW))
                .thenThrow(new ContextNotActiveException());

        assertThrows(ContextNotActiveException.class, () -> scheduler.deleteExpiredAuthTokens(null));

        verify(authTokenService).deleteExpiredAuthTokens(NOW);
    }

    @Test
    void deleteExpiredAuthTokens_RuntimeException_DoesNotPropagateException() {
        when(authTokenService.deleteExpiredAuthTokens(NOW))
                .thenThrow(new RuntimeException());

        assertDoesNotThrow(() -> scheduler.deleteExpiredAuthTokens(null));

        verify(authTokenService).deleteExpiredAuthTokens(NOW);
    }
}