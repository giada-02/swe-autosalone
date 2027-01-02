package com.autosalone.adapters.driving.schedulers;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.driving.quotation.ForExpiringQuotations;
import com.autosalone.config.ClockProducer;

import jakarta.enterprise.context.ContextNotActiveException;

@ExtendWith(MockitoExtension.class)
class QuotationExpirationSchedulerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForExpiringQuotations quotationExpiration;

    @InjectMocks
    private QuotationExpirationScheduler scheduler;

    @Test
    void checkExpiredQuotations_CallsServiceMethod() {
        when(quotationExpiration.expireOutdatedQuotations(TODAY)).thenReturn(new QuotationCleanupResult(2, 1, 1));

        scheduler.checkExpiredQuotations(null);

        verify(quotationExpiration).expireOutdatedQuotations(TODAY);
    }

    @Test
    void checkExpiredQuotations_ContextNotActiveException_ThrowsException() {
        when(quotationExpiration.expireOutdatedQuotations(TODAY))
                .thenThrow(new ContextNotActiveException());

        assertThrows(ContextNotActiveException.class, () -> scheduler.checkExpiredQuotations(null));

        verify(quotationExpiration).expireOutdatedQuotations(TODAY);
    }

    @Test
    void checkExpiredQuotations_RuntimeException_DoesNotPropagateException() {
        when(quotationExpiration.expireOutdatedQuotations(TODAY))
                .thenThrow(new RuntimeException());

        assertDoesNotThrow(() -> scheduler.checkExpiredQuotations(null));

        verify(quotationExpiration).expireOutdatedQuotations(TODAY);
    }
}