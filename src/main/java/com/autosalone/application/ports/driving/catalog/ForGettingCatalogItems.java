package com.autosalone.application.ports.driving.catalog;

import java.util.List;
import java.util.UUID;

import com.autosalone.domain.enums.CatalogItemType;
import com.autosalone.domain.models.catalog.PurchasableItem;

public interface ForGettingCatalogItems {

    public PurchasableItem getItemById(UUID id);

    public List<PurchasableItem> getPurchasableItems(String keyword, Boolean isArchived, CatalogItemType itemType);
}