package com.autosalone.adapters.driving.web.controllers;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.driving.web.dtos.requests.AccessoryPackageRequest;
import com.autosalone.adapters.driving.web.dtos.requests.AccessoryRequest;
import com.autosalone.adapters.driving.web.dtos.responses.CatalogItemResponse;
import com.autosalone.application.ports.driving.catalog.ForGettingCatalogItems;
import com.autosalone.application.ports.driving.catalog.ForManagingCatalogItems;
import com.autosalone.domain.enums.CatalogItemType;
import com.autosalone.domain.models.catalog.PurchasableItem;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
@Path("/catalog")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CatalogController {

    @Inject
    private ForGettingCatalogItems catalogQueries;

    @Inject
    private ForManagingCatalogItems catalogManager;

    @GET
    @RolesAllowed("OWNER")
    public Response getCatalogItems(
            @QueryParam("keyword") @Size(max = 50, message = "The keyword must not be over 50 characters") String keyword,
            @QueryParam("isArchived") Boolean isArchived,
            @QueryParam("itemType") CatalogItemType itemType) {
        List<PurchasableItem> items = catalogQueries.getPurchasableItems(keyword, isArchived, itemType);
        return Response.ok(items.stream().map(CatalogItemResponse::fromEntity).toList()).build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response getCatalogItemById(@PathParam("id") UUID id) {
        CatalogItemResponse item = CatalogItemResponse.fromEntity(catalogQueries.getItemById(id));
        return Response.ok(item).build(); // 200 OK
    }

    // accessory

    @POST
    @Path("/accessories")
    @RolesAllowed("OWNER")
    public Response addAccessory(@Valid AccessoryRequest request) {
        CatalogItemResponse accessory = CatalogItemResponse
                .fromEntity(catalogManager.addAccessory(request.name(), request.description(), request.basePrice()));

        URI location = URI.create("/catalog/" + accessory.id());
        return Response.created(location).entity(accessory).build(); // 201 Created
    }

    @PUT
    @Path("/accessories/{id}")
    @RolesAllowed("OWNER")
    public Response updateAccessory(@PathParam("id") UUID id, @Valid AccessoryRequest request) {
        CatalogItemResponse accessory = CatalogItemResponse.fromEntity(
                catalogManager.updateAccessory(id, request.name(), request.description(), request.basePrice()));
        return Response.ok(accessory).build(); // 200 OK
    }

    // accessory package

    @POST
    @Path("/accessory-packages")
    @RolesAllowed("OWNER")
    public Response addAccessoryPackage(@Valid AccessoryPackageRequest request) {
        CatalogItemResponse accessoryPackage = CatalogItemResponse.fromEntity(catalogManager
                .addAccessoryPackage(request.name(), request.description(), request.purchasableItemIds()));

        URI location = URI.create("/catalog/" + accessoryPackage.id());
        return Response.created(location).entity(accessoryPackage).build(); // 201 Created
    }

    @PUT
    @Path("/accessory-packages/{id}")
    @RolesAllowed("OWNER")
    public Response updateAccessoryPackage(@PathParam("id") UUID id, @Valid AccessoryPackageRequest request) {
        CatalogItemResponse accessoryPackage = CatalogItemResponse
                .fromEntity(catalogManager.updateAccessoryPackage(id, request.name(), request.description(),
                        request.purchasableItemIds()));
        return Response.ok(accessoryPackage).build(); // 200 OK
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response removeCatalogItem(@PathParam("id") UUID id) {
        catalogManager.removePurchasableItem(id);
        return Response.noContent().build(); // 204 No Content
    }

}