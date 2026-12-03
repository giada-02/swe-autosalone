package com.autosalone.application.ports.in.quotation;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import com.autosalone.dtos.requests.QuotationUpdateRequest;
import com.autosalone.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.dtos.responses.QuotationResponse;

public interface ForManagingQuotations {

    public QuotationResponse addQuotation(SalesDocumentCreateRequest request);

    public QuotationResponse updateQuotation(UUID id, QuotationUpdateRequest request);

    public QuotationResponse cloneQuotation(UUID id);

    public QuotationResponse issueQuotation(UUID id);

    public QuotationResponse archiveQuotation(UUID id);

    public QuotationResponse unarchiveQuotation(UUID id);

    public QuotationResponse addItemsToQuotation(UUID quotationId, Set<UUID> catalogItemIds);

    public QuotationResponse updateAppliedItemPrice(UUID quotationId, UUID catalogItemId, BigDecimal newPrice);

    public QuotationResponse removeItemsFromQuotation(UUID quotationId, Set<UUID> catalogItemIds);
}