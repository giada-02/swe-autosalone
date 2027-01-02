package com.autosalone.application.ports.driven;

import com.autosalone.domain.models.Quotation;
import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.enums.QuotationStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ForStoringQuotations {

    public Optional<Quotation> findById(UUID id);

    public default Quotation getQuotationById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Quotation not found of id: " + id));
    }

    public List<Quotation> findQuotations(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived, UUID vehicleId,
            UUID customerId, List<QuotationStatus> statusList, LocalDate today);

    public List<Quotation> findExpiredQuotations(LocalDate currentDate);

    public List<Quotation> findOpenQuotationsByVehicle(UUID vehicleId, UUID excludeQuotationId);

    public boolean existsIssuedQuotationForVehicle(UUID vehicleId);

    public Quotation save(Quotation quotation);
}