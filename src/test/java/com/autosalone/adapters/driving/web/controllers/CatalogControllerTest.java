package com.autosalone.adapters.driving.web.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.AccessoryPackageRequest;
import com.autosalone.adapters.driving.web.dtos.requests.AccessoryRequest;
import com.autosalone.adapters.driving.web.dtos.responses.CatalogItemResponse;
import com.autosalone.application.ports.driving.catalog.ForGettingCatalogItems;
import com.autosalone.application.ports.driving.catalog.ForManagingCatalogItems;
import com.autosalone.domain.enums.CatalogItemType;
import com.autosalone.domain.models.catalog.Accessory;
import com.autosalone.domain.models.catalog.AccessoryPackage;

import jakarta.ws.rs.core.Response;

@ExtendWith(MockitoExtension.class)
class CatalogControllerTest {

    @Mock
    private ForGettingCatalogItems catalogQueries;

    @Mock
    private ForManagingCatalogItems catalogManager;

    @InjectMocks
    private CatalogController catalogController;

    private UUID accessoryId;
    private UUID accessoryPackageId;
    private AccessoryRequest accessoryRequest;
    private AccessoryPackageRequest accessoryPackageRequest;
    private Accessory accessory;
    private AccessoryPackage accessoryPackage;

    @BeforeEach
    void setUp() {
        accessoryId = UUID.randomUUID();
        accessoryPackageId = UUID.randomUUID();
        accessoryRequest = new AccessoryRequest("Accessorio", null, new BigDecimal("50.00"));
        accessoryPackageRequest = new AccessoryPackageRequest("Pacchetto", "Descrizione", null);
        accessory = mock(Accessory.class);
        accessoryPackage = mock(AccessoryPackage.class);
    }

    @Test
    void getCatalogItems_Returns200AndList() {
        when(catalogQueries.getPurchasableItems(null, false, CatalogItemType.ACCESSORY))
                .thenReturn(List.of(accessory));

        Response response = catalogController.getCatalogItems(null, false, CatalogItemType.ACCESSORY);

        assertEquals(200, response.getStatus());

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(CatalogItemResponse.class, body.get(0));

        verify(catalogQueries).getPurchasableItems(null, false, CatalogItemType.ACCESSORY);
    }

    @Test
    void getCatalogItemById_Returns200AndItem() {
        when(catalogQueries.getItemById(accessoryId)).thenReturn(accessory);

        Response response = catalogController.getCatalogItemById(accessoryId);

        assertEquals(200, response.getStatus());
        assertInstanceOf(CatalogItemResponse.class, response.getEntity());
        verify(catalogQueries).getItemById(accessoryId);
    }

    // accessory

    @Test
    void addAccessory_Returns201AndLocationHeaderWithBody() {
        when(catalogManager.addAccessory(accessoryRequest.name(), accessoryRequest.description(),
                accessoryRequest.basePrice())).thenReturn(accessory);
        when(accessory.getId()).thenReturn(accessoryId);

        Response response = catalogController.addAccessory(accessoryRequest);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/catalog/" + accessoryId));
    }

    @Test
    void updateAccessory_Returns200AndUpdatedAccessory() {
        when(catalogManager.updateAccessory(accessoryId, accessoryRequest.name(), accessoryRequest.description(),
                accessoryRequest.basePrice())).thenReturn(accessory);

        Response response = catalogController.updateAccessory(accessoryId, accessoryRequest);

        assertEquals(200, response.getStatus());
        verify(catalogManager).updateAccessory(accessoryId, accessoryRequest.name(), accessoryRequest.description(),
                accessoryRequest.basePrice());
    }

    // accessory package

    @Test
    void addAccessoryPackage_Returns201AndLocationHeaderWithBody() {
        when(catalogManager.addAccessoryPackage(accessoryPackageRequest.name(),
                accessoryPackageRequest.description(), accessoryPackageRequest.purchasableItemIds()))
                .thenReturn(accessoryPackage);
        when(accessoryPackage.getId()).thenReturn(accessoryPackageId);

        Response response = catalogController.addAccessoryPackage(accessoryPackageRequest);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/catalog/" + accessoryPackageId));
    }

    @Test
    void updateAccessoryPackage_Returns200AndUpdatedAccessoryPackage() {
        when(catalogManager.updateAccessoryPackage(accessoryPackageId, accessoryPackageRequest.name(),
                accessoryPackageRequest.description(), accessoryPackageRequest.purchasableItemIds()))
                .thenReturn(accessoryPackage);

        Response response = catalogController.updateAccessoryPackage(accessoryPackageId,
                accessoryPackageRequest);

        assertEquals(200, response.getStatus());
        verify(catalogManager).updateAccessoryPackage(accessoryPackageId, accessoryPackageRequest.name(),
                accessoryPackageRequest.description(), accessoryPackageRequest.purchasableItemIds());
    }

    @Test
    void removeCatalogItem_Returns204NoContent() {
        Response response = catalogController.removeCatalogItem(accessoryId);

        assertEquals(204, response.getStatus());
        verify(catalogManager).removePurchasableItem(accessoryId);
    }
}