package com.autosalone.application.ports.in.quotation;

import java.time.LocalDate;

import com.autosalone.application.outputs.QuotationCleanupResult;

public interface ForExpiringQuotations {

    public QuotationCleanupResult expireOutdatedQuotations(LocalDate today);
}