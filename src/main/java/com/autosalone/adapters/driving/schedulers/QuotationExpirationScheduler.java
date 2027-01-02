package com.autosalone.adapters.driving.schedulers;

import java.time.Clock;
import java.time.LocalDate;

import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.driving.quotation.ForExpiringQuotations;
import com.autosalone.config.ClockProducer;

import jakarta.enterprise.concurrent.Asynchronous;
import jakarta.enterprise.concurrent.Schedule;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.Startup;
import jakarta.inject.Inject;

@ApplicationScoped
public class QuotationExpirationScheduler {

    @Inject
    private Clock clock;

    @Inject
    private ForExpiringQuotations quotationExpiration;

    // Esecuzione: tutti i giorni alle 00:01, ora italiana.
    // Si attiva all'avvio dell'applicazione.
    @Asynchronous(runAt = @Schedule(cron = "0 1 0 * * *", zone = ClockProducer.TIME_ZONE))
    public void checkExpiredQuotations(@Observes Startup event) {
        try {
            System.out.println("[QuotationExpirationJob] Started: checking for quotations past their expiration date");

            LocalDate today = LocalDate.now(clock);
            QuotationCleanupResult result = quotationExpiration.expireOutdatedQuotations(today);

            System.out.println(
                    "[QuotationExpirationJob] Completed: " + result.expiredQuotations() + " quotations expired, "
                            + result.voidedContracts() + " draft contracts voided, "
                            + result.freedVehicles() + " vehicles made available");
        } catch (ContextNotActiveException e) {
            System.err.println(
                    "[QuotationExpirationJob] Stopped: the application that scheduled this job is no longer active");
            throw e;
        } catch (RuntimeException e) {
            System.err.println(
                    "[QuotationExpirationJob] Failed: no quotation was expired, retrying at the next scheduled run");
            e.printStackTrace();
        }
    }
}
