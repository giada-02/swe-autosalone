package com.autosalone.adapters.driving;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.driving.dtos.requests.CatalogItemIdsRequest;
import com.autosalone.adapters.driving.dtos.requests.CatalogItemPriceUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.ContractCancelRequest;
import com.autosalone.adapters.driving.dtos.requests.ContractConfirmRequest;
import com.autosalone.adapters.driving.dtos.requests.ContractUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.PaymentRecordRequest;
import com.autosalone.adapters.driving.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.driving.dtos.responses.ContractCustomerResponse;
import com.autosalone.adapters.driving.dtos.responses.ContractResponse;
import com.autosalone.adapters.driving.dtos.responses.TransactionResponse;
import com.autosalone.adapters.driving.utils.DateParser;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.ports.driving.contract.ForGettingContracts;
import com.autosalone.application.ports.driving.contract.ForManagingContractItems;
import com.autosalone.application.ports.driving.contract.ForManagingContractTransactions;
import com.autosalone.application.ports.driving.contract.ForManagingContracts;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Transaction;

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
@Path("/contracts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContractController {

    @Inject
    private Clock clock;

    @Inject
    private ForGettingContracts contractQueries;

    @Inject
    private ForManagingContracts contractManager;

    @Inject
    private ForManagingContractTransactions contractTransactions;

    @Inject
    private ForManagingContractItems contractItems;

    @Context
    private SecurityContext securityContext;

    @GET
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getContracts(
            @QueryParam("dateFrom") String dateFromString,
            @QueryParam("dateTo") String dateToString,
            @QueryParam("isArchived") Boolean isArchived,
            @QueryParam("vehicleId") UUID vehicleId,
            @QueryParam("customerId") UUID customerId,
            @QueryParam("statusList") List<ContractStatus> statusList) {
        LocalDate dateFrom = DateParser.parseDate(dateFromString);
        LocalDate dateTo = DateParser.parseDate(dateToString);

        if (securityContext.isUserInRole("CUSTOMER")) {
            customerId = UUID.fromString(securityContext.getUserPrincipal().getName());

            List<ContractStatus> filteredStatusList = (statusList == null || statusList.isEmpty())
                    ? List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED, ContractStatus.CANCELED,
                            ContractStatus.VOIDED)
                    : statusList.stream().filter(status -> status != ContractStatus.DRAFT).toList();

            if (filteredStatusList.isEmpty()) {
                return Response.ok(List.of()).build(); // 200 OK
            }

            List<Contract> contracts = contractQueries.getContracts(dateFrom, dateTo, isArchived, vehicleId, customerId,
                    filteredStatusList);
            return Response
                    .ok(contracts.stream().map((contract) -> ContractCustomerResponse.fromEntity((contract))).toList())
                    .build(); // 200 OK
        }

        List<Contract> contracts = contractQueries.getContracts(dateFrom, dateTo, isArchived, vehicleId, customerId,
                statusList);
        return Response.ok(contracts.stream().map((contract) -> ContractResponse.fromEntity((contract))).toList())
                .build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({ "OWNER", "CUSTOMER" })
    public Response getContractById(@PathParam("id") UUID id) {
        Contract contract = contractQueries.getContractById(id);

        if (securityContext.isUserInRole("CUSTOMER")) {
            String loggedInUserId = securityContext.getUserPrincipal().getName();

            if (!contract.getCustomer().getId().toString().equals(loggedInUserId)
                    || contract.getStatus() == ContractStatus.DRAFT) {
                throw new ForbiddenException("You do not have access to this contract");
            }

            return Response.ok(ContractCustomerResponse.fromEntity(contract)).build();// 200 OK
        }
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @POST
    @RolesAllowed("OWNER")
    public Response addContract(@Valid SalesDocumentCreateRequest request) {
        LocalDate today = LocalDate.now(clock);
        Contract contract = contractManager.addContract(request.vehicleId(), request.customerId(), today);
        URI location = URI.create("/contracts/" + contract.getId());
        return Response.created(location).entity(ContractResponse.fromEntity(contract)).build(); // 201 Created
    }

    @POST
    @Path("/from-quotation/{quotationId}")
    @RolesAllowed("OWNER")
    public Response createContractFromQuotation(@PathParam("quotationId") UUID quotationId) {
        LocalDate today = LocalDate.now(clock);
        Contract contract = contractManager.createContractFromQuotation(quotationId, today);
        URI location = URI.create("/contracts/" + contract.getId());
        return Response.created(location).entity(ContractResponse.fromEntity(contract)).build(); // 201 Created
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response updateContract(@PathParam("id") UUID id, @Valid ContractUpdateRequest request) {
        Contract contract = contractManager.updateContract(id, request.toInput());
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/confirm")
    @RolesAllowed("OWNER")
    public Response confirmContract(@PathParam("id") UUID id, @Valid ContractConfirmRequest request) {
        LocalDate today = LocalDate.now(clock);
        Contract contract = contractManager.confirmContract(id, request.depositAmount(),
                request.depositDate(), today);
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/complete")
    @RolesAllowed("OWNER")
    public Response completeContract(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        Contract contract = contractManager.completeContract(id, today);
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/cancel")
    @RolesAllowed("OWNER")
    public Response cancelContract(@PathParam("id") UUID id, @Valid ContractCancelRequest request) {
        Contract contract = contractManager.cancelContract(id, request.reason());
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/archive")
    @RolesAllowed("OWNER")
    public Response archiveContract(@PathParam("id") UUID id) {
        LocalDate today = LocalDate.now(clock);
        Contract contract = contractManager.archiveContract(id, today);
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/unarchive")
    @RolesAllowed("OWNER")
    public Response unarchiveContract(@PathParam("id") UUID id) {
        Contract contract = contractManager.unarchiveContract(id);
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    // payments

    @POST
    @Path("/{id}/payments")
    @RolesAllowed("OWNER")
    public Response addPaymentToContract(@PathParam("id") UUID id, @Valid PaymentRecordRequest request) {
        Transaction payment = contractTransactions.addPaymentToContract(id, request.description(),
                request.amount(), request.date());
        URI location = URI.create("/transactions/" + payment.getId());
        return Response.created(location).entity(TransactionResponse.fromEntity(payment)).build(); // 201 Created
    }

    @POST
    @Path("/{id}/refunds")
    @RolesAllowed("OWNER")
    public Response addRefundToContract(@PathParam("id") UUID id, @Valid PaymentRecordRequest request) {
        Transaction refund = contractTransactions.addRefundToContract(id, request.description(),
                request.amount(), request.date());
        URI location = URI.create("/transactions/" + refund.getId());
        return Response.created(location).entity(TransactionResponse.fromEntity(refund)).build(); // 201 Created
    }

    // items

    @POST
    @Path("/{id}/items")
    @RolesAllowed("OWNER")
    public Response addItemsToContract(@PathParam("id") UUID id, @Valid CatalogItemIdsRequest request) {
        Contract contract = contractItems.addItemsToContract(id, request.catalogItemIds());
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @PUT
    @Path("/{id}/items/{itemId}/price")
    @RolesAllowed("OWNER")
    public Response updateAppliedItemPrice(
            @PathParam("id") UUID contractId,
            @PathParam("itemId") UUID itemId,
            @Valid CatalogItemPriceUpdateRequest request) {
        Contract contract = contractItems.updateAppliedItemPrice(contractId, itemId, request.newPrice());
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }

    @POST
    @Path("/{id}/items/remove")
    @RolesAllowed("OWNER")
    public Response removeItemsFromContract(@PathParam("id") UUID id, @Valid CatalogItemIdsRequest request) {
        Contract contract = contractItems.removeItemsFromContract(id, request.catalogItemIds());
        return Response.ok(ContractResponse.fromEntity(contract)).build(); // 200 OK
    }
}