package com.autosalone.application.ports.driving.quotation;

import com.autosalone.application.outputs.QuotationCleanupResult;

public interface ForExpiringQuotations {

    public QuotationCleanupResult expireOutdatedQuotations();
}