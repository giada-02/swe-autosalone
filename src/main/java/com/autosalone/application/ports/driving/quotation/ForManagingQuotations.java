package com.autosalone.application.ports.driving.quotation;

import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.QuotationUpdateInput;
import com.autosalone.domain.models.Quotation;

public interface ForManagingQuotations {

    public Quotation addQuotation(UUID vehicleId, UUID customerId, LocalDate today);

    public Quotation updateQuotation(UUID id, QuotationUpdateInput input);

    public Quotation cloneQuotation(UUID id, LocalDate today);

    public Quotation issueQuotation(UUID id, LocalDate today);

    public Quotation archiveQuotation(UUID id, LocalDate today);

    public Quotation unarchiveQuotation(UUID id);
}