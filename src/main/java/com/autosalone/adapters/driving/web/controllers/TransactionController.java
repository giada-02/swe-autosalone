package com.autosalone.adapters.driving.web.controllers;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.autosalone.adapters.driving.web.dtos.requests.GeneralTransactionRequest;
import com.autosalone.adapters.driving.web.dtos.responses.TransactionResponse;
import com.autosalone.adapters.driving.web.utils.DateParser;
import com.autosalone.application.ports.driving.transaction.ForCreatingTransactions;
import com.autosalone.application.ports.driving.transaction.ForGettingTransactions;
import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
@Path("/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransactionController {

    @Inject
    private ForGettingTransactions transactionQueries;

    @Inject
    private ForCreatingTransactions transactionCreation;

    @GET
    @RolesAllowed("OWNER")
    public Response getTransactions(
            @QueryParam("dateFrom") String dateFromString,
            @QueryParam("dateTo") String dateToString,
            @QueryParam("type") TransactionType type,
            @QueryParam("sortOrder") @DefaultValue("DESC") SortOrder sortOrder) {

        LocalDate dateFrom = DateParser.parseDate(dateFromString);
        LocalDate dateTo = DateParser.parseDate(dateToString);
        List<Transaction> transactions = transactionQueries.getTransactions(dateFrom, dateTo, type, sortOrder);
        return Response.ok(transactions.stream().map(TransactionResponse::fromEntity).toList()).build(); // 200 OK
    }

    @GET
    @Path("/{id}")
    @RolesAllowed("OWNER")
    public Response getTransactionById(@PathParam("id") UUID id) {
        Transaction transaction = transactionQueries.getTransactionById(id);
        return Response.ok(TransactionResponse.fromEntity(transaction)).build(); // 200 OK
    }

    @GET
    @Path("/summary")
    @RolesAllowed("OWNER")
    public Response getSummary(
            @QueryParam("dateFrom") String dateFromString,
            @QueryParam("dateTo") String dateToString) {

        LocalDate dateFrom = DateParser.parseDate(dateFromString);
        LocalDate dateTo = DateParser.parseDate(dateToString);

        BigDecimal incomes = transactionQueries.getSumOfIncomes(dateFrom, dateTo);
        BigDecimal expenses = transactionQueries.getSumOfExpenses(dateFrom, dateTo);

        BigDecimal totalIncomes = incomes != null ? incomes : BigDecimal.ZERO;
        BigDecimal totalExpenses = expenses != null ? expenses : BigDecimal.ZERO;

        return Response.ok(Map.of(
                "totalIncomes", totalIncomes,
                "totalExpenses", totalExpenses,
                "balance", totalIncomes.subtract(totalExpenses))).build(); // 200 OK
    }

    @POST
    @Path("/expenses")
    @RolesAllowed("OWNER")
    public Response createGeneralExpense(@Valid GeneralTransactionRequest request) {
        Transaction transaction = transactionCreation.createGeneralExpense(request.reason(), request.amount(),
                request.date());
        URI location = URI.create("/transactions/" + transaction.getId());
        return Response.created(location).entity(TransactionResponse.fromEntity(transaction)).build(); // 201 Created
    }

    @POST
    @Path("/incomes")
    @RolesAllowed("OWNER")
    public Response createGeneralIncome(@Valid GeneralTransactionRequest request) {
        Transaction transaction = transactionCreation.createGeneralIncome(request.reason(), request.amount(),
                request.date());
        URI location = URI.create("/transactions/" + transaction.getId());
        return Response.created(location).entity(TransactionResponse.fromEntity(transaction)).build(); // 201 Created
    }
}