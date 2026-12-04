package com.autosalone.application.ports.in.quotation;

import com.autosalone.adapters.in.dtos.responses.QuotationCleanupResponse;

public interface ForExpiringQuotations {

    public QuotationCleanupResponse expireOutdatedQuotations();
}