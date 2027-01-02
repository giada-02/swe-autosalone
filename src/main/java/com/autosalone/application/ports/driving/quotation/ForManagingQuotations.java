package com.autosalone.application.ports.driving.quotation;

import java.util.UUID;

import com.autosalone.application.inputs.QuotationUpdateInput;
import com.autosalone.domain.models.Quotation;

public interface ForManagingQuotations {

    public Quotation addQuotation(UUID vehicleId, UUID customerId);

    public Quotation updateQuotation(UUID id, QuotationUpdateInput input);

    public Quotation cloneQuotation(UUID id);

    public Quotation issueQuotation(UUID id);

    public Quotation archiveQuotation(UUID id);

    public Quotation unarchiveQuotation(UUID id);
}