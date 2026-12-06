package com.autosalone.application.services;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.application.ports.in.catalog.ForGettingCatalogItems;
import com.autosalone.application.ports.in.catalog.ForManagingCatalogItems;
import com.autosalone.application.ports.out.ForStoringCatalogItems;
import com.autosalone.domain.enums.CatalogItemType;
import com.autosalone.domain.models.catalog.Accessory;
import com.autosalone.domain.models.catalog.AccessoryPackage;
import com.autosalone.domain.models.catalog.PurchasableItem;
import com.autosalone.domain.models.catalog.visitors.HierarchyValidationVisitor;
import com.autosalone.utils.Utils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CatalogService implements ForGettingCatalogItems, ForManagingCatalogItems {

    @Inject
    private ForStoringCatalogItems catalogRepository;

    // read

    @Override
    public PurchasableItem getItemById(UUID id) {
        return catalogRepository.getItemById(id);
    }

    @Override
    public List<PurchasableItem> getPurchasableItems(String keyword, Boolean isArchived,
            CatalogItemType itemType) {
        String sanitizedKeyword = Utils.sanitizeLikeKeyword(keyword);
        Class<? extends PurchasableItem> entityClass = itemType != null ? itemType.getEntityClass() : null;
        return catalogRepository.findPurchasableItems(sanitizedKeyword, isArchived, entityClass);
    }

    // write

    // accessory

    @Override
    @Transactional
    public PurchasableItem addAccessory(String name, String description, BigDecimal basePrice) {
        Accessory accessory = new Accessory(name, description, basePrice);
        catalogRepository.save(accessory);
        return accessory;
    }

    @Override
    @Transactional
    public PurchasableItem updateAccessory(UUID accessoryId, String name, String description, BigDecimal basePrice) {
        PurchasableItem item = getItemById(accessoryId);

        if (!(item instanceof Accessory accessory)) {
            throw new ResourceNotFoundException("This id does not belong to an accessory: " + accessoryId);
        }

        if (catalogRepository.isItemInUse(accessoryId) && !accessory.hasSameDetails(name, description)) {
            throw new IllegalStateException(
                    "Cannot change the name or description of an accessory in use. You can only update its base price.");
        }

        accessory.setName(name);
        accessory.setDescription(description);
        accessory.setBasePrice(basePrice);

        catalogRepository.save(accessory);
        return accessory;
    }

    // accessory package

    @Override
    @Transactional
    public PurchasableItem addAccessoryPackage(String name, String description, Set<UUID> purchasableItemIds) {
        AccessoryPackage accessoryPackage = new AccessoryPackage(name, description);

        if (purchasableItemIds == null || purchasableItemIds.isEmpty()) {
            catalogRepository.save(accessoryPackage);
            return accessoryPackage;
        }

        HierarchyValidationVisitor inspector = new HierarchyValidationVisitor(null);

        for (UUID itemId : purchasableItemIds) {
            PurchasableItem childItem = getItemById(itemId);
            childItem.accept(inspector);
            accessoryPackage.addItem(childItem);
        }

        catalogRepository.save(accessoryPackage);
        return accessoryPackage;
    }

    @Override
    @Transactional
    public PurchasableItem updateAccessoryPackage(UUID accessoryPackageId, String name, String description,
            Set<UUID> purchasableItemIds) {
        PurchasableItem item = getItemById(accessoryPackageId);

        if (!(item instanceof AccessoryPackage accessoryPackage)) {
            throw new ResourceNotFoundException(
                    "This id does not belong to an accessory package: " + accessoryPackageId);
        }

        if (catalogRepository.isItemInUse(accessoryPackageId)) {
            throw new IllegalStateException(
                    "Cannot modify an accessory package that is currently in use in sales documents or other packages. Archive it and create a new one instead.");
        }

        accessoryPackage.setName(name);
        accessoryPackage.setDescription(description);

        Set<UUID> safeNewItemIds = (purchasableItemIds == null) ? Collections.emptySet() : purchasableItemIds;

        if (!safeNewItemIds.isEmpty()) {
            HierarchyValidationVisitor inspector = new HierarchyValidationVisitor(accessoryPackageId);

            for (UUID itemId : safeNewItemIds) {
                PurchasableItem childItem = getItemById(itemId);
                childItem.accept(inspector);
            }
        }

        Set<UUID> currentItemIds = accessoryPackage.getItems().stream()
                .map(PurchasableItem::getId)
                .collect(Collectors.toSet());

        if (safeNewItemIds.equals(currentItemIds)) {
            catalogRepository.save(accessoryPackage);
            return accessoryPackage;
        }

        // rimuovere gli elementi che non sono più nella nuova lista
        // se safeNewItemIds è vuoto rimuoverà tutto
        List<PurchasableItem> itemsToRemove = accessoryPackage.getItems().stream()
                .filter(child -> !safeNewItemIds.contains(child.getId()))
                .toList();

        for (PurchasableItem child : itemsToRemove) {
            accessoryPackage.removeItem(child);
        }

        // aggiungere i nuovi elementi che prima non c'erano
        for (UUID newId : safeNewItemIds) {
            if (!currentItemIds.contains(newId)) {
                PurchasableItem childToAdd = getItemById(newId);
                accessoryPackage.addItem(childToAdd);
            }
        }

        catalogRepository.save(accessoryPackage);
        return accessoryPackage;
    }

    // delete

    @Override
    @Transactional
    public void removePurchasableItem(UUID itemId) {
        PurchasableItem item = getItemById(itemId);

        if (catalogRepository.isItemInUse(itemId)) {
            item.archive();
            catalogRepository.save(item);
        } else {
            catalogRepository.delete(item);
        }
    }
}