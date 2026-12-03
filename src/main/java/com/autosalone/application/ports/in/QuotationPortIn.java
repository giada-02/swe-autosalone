package com.autosalone.application.ports.in;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.autosalone.dtos.requests.QuotationUpdateRequest;
import com.autosalone.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.dtos.responses.QuotationResponse;
import com.autosalone.dtos.responses.QuotationCleanupResponse;
import com.autosalone.dtos.responses.QuotationCustomerResponse;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.models.Quotation;

public interface QuotationPortIn {

    // get quotation by id

    public Quotation getQuotationById(UUID id);

    public QuotationResponse getQuotationResponseById(UUID id);

    public QuotationCustomerResponse getQuotationCustomerResponseById(UUID id);

    // get quotations

    public List<QuotationResponse> getQuotationsForOwner(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived,
            UUID vehicleId, UUID customerId, List<QuotationStatus> statusList);

    public List<QuotationCustomerResponse> getQuotationsForCustomer(LocalDate dateFrom, LocalDate dateTo,
            Boolean isArchived, UUID vehicleId, UUID customerId, List<QuotationStatus> statusList);

    public List<QuotationResponse> getVisibleQuotationsForCustomer(UUID customerId);

    // create / update

    public QuotationResponse addQuotation(SalesDocumentCreateRequest request);

    public QuotationResponse cloneQuotation(UUID id);

    public QuotationResponse issueQuotation(UUID id);

    public QuotationResponse archiveQuotation(UUID id);

    public QuotationResponse unarchiveQuotation(UUID id);

    public QuotationResponse updateQuotation(UUID id, QuotationUpdateRequest request);

    public QuotationCleanupResponse expireOutdatedQuotations();

    // items

    public QuotationResponse addItemsToQuotation(UUID quotationId, Set<UUID> catalogItemIds);

    public QuotationResponse updateAppliedItemPrice(UUID quotationId, UUID catalogItemId, BigDecimal newPrice);

    public QuotationResponse removeItemsFromQuotation(UUID quotationId, Set<UUID> catalogItemIds);

}