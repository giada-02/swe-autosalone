package com.autosalone.adapters.in;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.in.dtos.requests.CatalogItemIdsRequest;
import com.autosalone.adapters.in.dtos.requests.CatalogItemPriceUpdateRequest;
import com.autosalone.adapters.in.dtos.requests.QuotationUpdateRequest;
import com.autosalone.adapters.in.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.in.dtos.responses.QuotationCustomerResponse;
import com.autosalone.adapters.in.dtos.responses.QuotationResponse;
import com.autosalone.adapters.in.utils.DateParser;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.outputs.QuotationCleanupResult;
import com.autosalone.application.ports.in.quotation.ForExpiringQuotations;
import com.autosalone.application.ports.in.quotation.ForGettingQuotations;
import com.autosalone.application.ports.in.quotation.ForManagingQuotationItems;
import com.autosalone.application.ports.in.quotation.ForManagingQuotations;
import com.autosalone.domain.enums.QuotationStatus;
import com.autosalone.domain.models.Quotation;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ApplicationScoped
@Path("/quotations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class QuotationController {

    @Inject
    private Clock clock;

    @Inject
    private ForGettingQuotations quotationQueries;

    @Inject
    private ForManagingQuotations quotationManagement;

    @Inject
    private ForManagingQuotationItems quotationItems;

    @Inject
    private ForExpiringQuotations quotationExpiration;

    @Context
    private SecurityContext securityContext;

    @GET
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getQuotations(
            @QueryParam("dateFrom") String dateFromString,
            @QueryParam("dateTo") String dateToString,
            @QueryParam("isArchived") Boolean isArchived,
            @QueryParam("vehicleId") UUID vehicleId,
            @QueryParam("customerId") UUID customerId,
            @QueryParam("statusList") List<QuotationStatus> statusList) {
        LocalDate today = LocalDate.now(clock);
        LocalDate dateFrom = DateParser.parseDate(dateFromString);
        LocalDate dateTo = DateParser.parseDate(dateToString);

        if (securityContext.isUserInRole("CUSTOMER")) {
            customerId = UUID.fromString(securityContext.getUserPrincipal().getName());

            List<QuotationStatus> filteredStatusList = (statusList == null || statusList.isEmpty())
                    ? List.of(QuotationStatus.ISSUED, QuotationStatus.ACCEPTED, QuotationStatus.EXPIRED,
                            QuotationStatus.VOIDED)
                    : statusList.stream().filter(status -> status != QuotationStatus.DRAFT).toList();

            if (filteredStatusList.isEmpty()) {
                return Response.ok(List.of()).build(); // 200 OK
            }

            List<Quotation> quotations = quotationQueries.getQuotations(dateFrom, dateTo,
                    isArchived, vehicleId, customerId, filteredStatusList);
            return Response
                    .ok(quotations.stream().map((quotation) -> QuotationCustomerResponse.fromEntity(quotation, today))
                            .toList())
                    .build(); // 200 OK
        }

        List<Quotation> quotations = quotationQueries.getQuotations(dateFrom, dateTo, isArchived,
                vehicleId, customerId, statusList);
        return Response
                .ok(quotations.stream().map((quotation) -> QuotationResponse.fromEntity(quotation, today)).toList())
                .build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getQuotationById(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        Quotation quotation = quotationQueries.getQuotationById(id);

        if (securityContext.isUserInRole("CUSTOMER")) {
            String loggedInUserId = securityContext.getUserPrincipal().getName();

            if (!quotation.getCustomer().getId().toString().equals(loggedInUserId)
                    || quotation.getStatus(today) == QuotationStatus.DRAFT) {
                throw new ForbiddenException("You do not have access to this quotation");
            }
            return Response.ok(QuotationCustomerResponse.fromEntity(quotation, today)).build(); // 200 OK
        }
        return Response.ok(QuotationResponse.fromEntity(quotation, today)).build(); // 200 OK
    }

    @POST
    @RolesAllowed("OWNER")
    public Response addQuotation(@Valid SalesDocumentCreateRequest request) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse
                .fromEntity(quotationManagement.addQuotation(request.vehicleId(), request.customerId()), today);
        URI location = URI.create("/quotations/" + quotation.id());
        return Response.created(location).entity(quotation).build(); // 201 Created
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response updateQuotation(@PathParam("id") UUID id, @Valid QuotationUpdateRequest request) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse.fromEntity(
                quotationManagement.updateQuotation(id, request.toQuotationUpdate()),
                today);
        return Response.ok(quotation).build(); // 200 OK
    }

    @POST
    @Path("/{id}/clone")
    @RolesAllowed("OWNER")
    public Response cloneQuotation(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse.fromEntity(quotationManagement.cloneQuotation(id), today);
        URI location = URI.create("/quotations/" + quotation.id());
        return Response.created(location).entity(quotation).build(); // 201 Created
    }

    @PUT
    @Path("/{id}/issue")
    @RolesAllowed("OWNER")
    public Response issueQuotation(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse.fromEntity(quotationManagement.issueQuotation(id), today);
        return Response.ok(quotation).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/archive")
    @RolesAllowed("OWNER")
    public Response archiveQuotation(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse.fromEntity(quotationManagement.archiveQuotation(id), today);
        return Response.ok(quotation).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/unarchive")
    @RolesAllowed("OWNER")
    public Response unarchiveQuotation(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse.fromEntity(quotationManagement.unarchiveQuotation(id), today);
        return Response.ok(quotation).build(); // 200 OK
    }

    // items

    @POST
    @Path("/{id}/items")
    @RolesAllowed("OWNER")
    public Response addItemsToQuotation(@PathParam("id") UUID id, @Valid CatalogItemIdsRequest request) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse
                .fromEntity(quotationItems.addItemsToQuotation(id, request.catalogItemIds()), today);
        return Response.ok(quotation).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/items/{itemId}/price")
    @RolesAllowed("OWNER")
    public Response updateAppliedItemPrice(
            @PathParam("id") UUID quotationId,
            @PathParam("itemId") UUID itemId,
            @Valid CatalogItemPriceUpdateRequest request) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse
                .fromEntity(quotationItems.updateAppliedItemPrice(quotationId, itemId, request.newPrice()), today);
        return Response.ok(quotation).build(); // 200 OK
    }

    @POST
    @Path("/{id}/items/remove")
    @RolesAllowed("OWNER")
    public Response removeItemsFromQuotation(@PathParam("id") UUID id, @Valid CatalogItemIdsRequest request) {
        LocalDate today = LocalDate.now(clock);
        QuotationResponse quotation = QuotationResponse
                .fromEntity(quotationItems.removeItemsFromQuotation(id, request.catalogItemIds()), today);
        return Response.ok(quotation).build(); // 200 OK
    }

    @POST
    @Path("/expire-outdated")
    @RolesAllowed("OWNER")
    public Response expireOutdatedQuotations() {
        QuotationCleanupResult response = quotationExpiration.expireOutdatedQuotations();
        return Response.ok(response).build(); // 200 OK
    }
}