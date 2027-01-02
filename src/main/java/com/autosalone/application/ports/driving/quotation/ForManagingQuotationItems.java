package com.autosalone.application.ports.driving.quotation;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import com.autosalone.domain.models.Quotation;

public interface ForManagingQuotationItems {

    public Quotation addItemsToQuotation(UUID quotationId, Set<UUID> catalogItemIds);

    public Quotation updateAppliedItemPrice(UUID quotationId, UUID catalogItemId, BigDecimal newPrice);

    public Quotation removeItemsFromQuotation(UUID quotationId, Set<UUID> catalogItemIds);
}
