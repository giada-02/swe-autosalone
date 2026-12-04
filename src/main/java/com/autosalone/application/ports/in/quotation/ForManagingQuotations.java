package com.autosalone.application.ports.in.quotation;

import java.util.UUID;

import com.autosalone.application.records.QuotationUpdateRecord;
import com.autosalone.domain.models.Quotation;

public interface ForManagingQuotations {

    public Quotation addQuotation(UUID vehicleId, UUID customerId);

    public Quotation updateQuotation(UUID id, QuotationUpdateRecord request);

    public Quotation cloneQuotation(UUID id);

    public Quotation issueQuotation(UUID id);

    public Quotation archiveQuotation(UUID id);

    public Quotation unarchiveQuotation(UUID id);
}