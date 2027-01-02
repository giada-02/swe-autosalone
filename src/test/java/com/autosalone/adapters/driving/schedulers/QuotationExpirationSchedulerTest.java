package com.autosalone.adapters.driving.schedulers;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.driving.quotation.ForExpiringQuotations;

import jakarta.enterprise.context.ContextNotActiveException;

@ExtendWith(MockitoExtension.class)
class QuotationExpirationSchedulerTest {

    @Mock
    private ForExpiringQuotations quotationExpiration;

    @InjectMocks
    private QuotationExpirationScheduler scheduler;

    @Test
    void checkExpiredQuotations_CallsServiceMethod() {
        when(quotationExpiration.expireOutdatedQuotations()).thenReturn(new QuotationCleanupResult(2, 1, 1));

        scheduler.checkExpiredQuotations(null);

        verify(quotationExpiration).expireOutdatedQuotations();
    }

    @Test
    void checkExpiredQuotations_ContextNotActiveException_ThrowsException() {
        when(quotationExpiration.expireOutdatedQuotations())
                .thenThrow(new ContextNotActiveException());

        assertThrows(ContextNotActiveException.class, () -> scheduler.checkExpiredQuotations(null));

        verify(quotationExpiration).expireOutdatedQuotations();
    }

    @Test
    void checkExpiredQuotations_RuntimeException_DoesNotPropagateException() {
        when(quotationExpiration.expireOutdatedQuotations())
                .thenThrow(new RuntimeException());

        assertDoesNotThrow(() -> scheduler.checkExpiredQuotations(null));

        verify(quotationExpiration).expireOutdatedQuotations();
    }
}