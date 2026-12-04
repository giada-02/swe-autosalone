package com.autosalone.application.ports.in.quotation;

import com.autosalone.application.outputs.QuotationCleanupResult;

public interface ForExpiringQuotations {

    public QuotationCleanupResult expireOutdatedQuotations();
}