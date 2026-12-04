package com.autosalone.application.ports.in.quotation;

import java.util.UUID;

import com.autosalone.adapters.in.dtos.requests.QuotationUpdateRequest;
import com.autosalone.adapters.in.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.in.dtos.responses.QuotationResponse;

public interface ForManagingQuotations {

    public QuotationResponse addQuotation(SalesDocumentCreateRequest request);

    public QuotationResponse updateQuotation(UUID id, QuotationUpdateRequest request);

    public QuotationResponse cloneQuotation(UUID id);

    public QuotationResponse issueQuotation(UUID id);

    public QuotationResponse archiveQuotation(UUID id);

    public QuotationResponse unarchiveQuotation(UUID id);
}