package com.autosalone.application.ports.driven;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.models.catalog.PurchasableItem;

public interface ForStoringCatalogItems {

    public Optional<PurchasableItem> findById(UUID id);

    public default PurchasableItem getItemById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Item not found of id: " + id));
    }

    public List<PurchasableItem> findPurchasableItems(String keyword, Boolean isArchived,
            Class<? extends PurchasableItem> itemType);

    public boolean isItemInUse(UUID itemId);

    public PurchasableItem save(PurchasableItem item);

    public void delete(PurchasableItem item);
}