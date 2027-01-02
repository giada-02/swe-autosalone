package com.autosalone.application.ports.driving.quotation;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.models.Quotation;

public interface ForGettingQuotations {

    public Quotation getQuotationById(UUID id);

    public List<Quotation> getQuotations(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived, UUID vehicleId,
            UUID customerId, List<QuotationStatus> statusList, LocalDate today);
}