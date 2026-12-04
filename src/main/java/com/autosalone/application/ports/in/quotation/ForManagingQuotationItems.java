package com.autosalone.application.ports.in.quotation;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import com.autosalone.adapters.in.dtos.responses.QuotationResponse;

public interface ForManagingQuotationItems {

    public QuotationResponse addItemsToQuotation(UUID quotationId, Set<UUID> catalogItemIds);

    public QuotationResponse updateAppliedItemPrice(UUID quotationId, UUID catalogItemId, BigDecimal newPrice);

    public QuotationResponse removeItemsFromQuotation(UUID quotationId, Set<UUID> catalogItemIds);
}
