package com.autosalone.application.ports.in.quotation;

import com.autosalone.application.records.QuotationCleanupResult;

public interface ForExpiringQuotations {

    public QuotationCleanupResult expireOutdatedQuotations();
}