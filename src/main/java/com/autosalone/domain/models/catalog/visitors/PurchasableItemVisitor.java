package com.autosalone.domain.models.catalog.visitors;

import com.autosalone.domain.models.catalog.Accessory;
import com.autosalone.domain.models.catalog.AccessoryPackage;

public interface PurchasableItemVisitor {
    void visit(Accessory accessory);

    void visit(AccessoryPackage accessoryPackage);
}