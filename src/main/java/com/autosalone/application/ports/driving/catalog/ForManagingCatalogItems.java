package com.autosalone.application.ports.driving.catalog;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import com.autosalone.domain.models.catalog.PurchasableItem;

public interface ForManagingCatalogItems {

    public PurchasableItem addAccessory(String name, String description, BigDecimal basePrice);

    public PurchasableItem updateAccessory(UUID accessoryId, String name, String description, BigDecimal basePrice);

    public PurchasableItem addAccessoryPackage(String name, String description, Set<UUID> purchasableItemIds);

    public PurchasableItem updateAccessoryPackage(UUID accessoryPackageId, String name, String description,
            Set<UUID> purchasableItemIds);

    public void removePurchasableItem(UUID itemId);
}