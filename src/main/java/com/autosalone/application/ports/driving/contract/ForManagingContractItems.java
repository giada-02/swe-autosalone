package com.autosalone.application.ports.driving.contract;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import com.autosalone.domain.models.Contract;

public interface ForManagingContractItems {

    public Contract addItemsToContract(UUID contractId, Set<UUID> catalogItemIds);

    public Contract updateAppliedItemPrice(UUID contractId, UUID catalogItemId, BigDecimal newPrice);

    public Contract removeItemsFromContract(UUID contractId, Set<UUID> catalogItemIds);
}