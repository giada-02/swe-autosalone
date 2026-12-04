package com.autosalone.application.ports.in.quotation;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.in.dtos.responses.QuotationCustomerResponse;
import com.autosalone.adapters.in.dtos.responses.QuotationResponse;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.models.Quotation;

public interface ForGettingQuotations {

    public Quotation getQuotationById(UUID id);

    public QuotationResponse getQuotationResponseById(UUID id);

    public QuotationCustomerResponse getQuotationCustomerResponseById(UUID id);

    public List<QuotationResponse> getQuotationsForOwner(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived,
            UUID vehicleId, UUID customerId, List<QuotationStatus> statusList);

    public List<QuotationCustomerResponse> getQuotationsForCustomer(LocalDate dateFrom, LocalDate dateTo,
            Boolean isArchived, UUID vehicleId, UUID customerId, List<QuotationStatus> statusList);
}