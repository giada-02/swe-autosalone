package com.autosalone.adapters.driving.schedulers;

import java.time.Clock;
import java.time.Instant;

import com.autosalone.application.ports.driving.auth_token.ForManagingAuthTokens;
import com.autosalone.config.ClockProducer;

import jakarta.enterprise.concurrent.Asynchronous;
import jakarta.enterprise.concurrent.Schedule;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.Startup;
import jakarta.inject.Inject;

@ApplicationScoped
public class AuthTokenExpirationScheduler {

    @Inject
    private Clock clock;

    @Inject
    private ForManagingAuthTokens authTokenService;

    // Esecuzione: ogni Domenica alle 03:00:00, ora italiana.
    // Si attiva all'avvio dell'applicazione.
    @Asynchronous(runAt = @Schedule(cron = "0 0 3 * * SUN", zone = ClockProducer.TIME_ZONE))
    public void deleteExpiredAuthTokens(@Observes Startup event) {
        try {
            System.out.println("[AuthTokenCleanupJob] Started: removing expired tokens");

            Instant now = Instant.now(clock);
            int deletedTokens = authTokenService.deleteExpiredAuthTokens(now);

            System.out.println("[AuthTokenCleanupJob] Completed: " + deletedTokens + " expired tokens removed");
        } catch (ContextNotActiveException e) {
            System.err.println(
                    "[AuthTokenCleanupJob] Stopped: the application that scheduled this job is no longer active");
            throw e;
        } catch (RuntimeException e) {
            System.err.println(
                    "[AuthTokenCleanupJob] Failed: no token was removed, retrying at the next scheduled run");
            e.printStackTrace();
        }
    }
}