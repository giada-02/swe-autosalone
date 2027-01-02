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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.web.dtos.requests.GeneralTransactionRequest;
import com.autosalone.adapters.driving.web.dtos.responses.TransactionResponse;
import com.autosalone.application.ports.driving.transaction.ForCreatingTransactions;
import com.autosalone.application.ports.driving.transaction.ForGettingTransactions;
import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;

import jakarta.ws.rs.core.Response;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Mock
    private ForGettingTransactions transactionQueries;

    @Mock
    private ForCreatingTransactions transactionCreation;

    @InjectMocks
    private TransactionController transactionController;

    private UUID transactionId;
    private Transaction mockTransaction;
    private GeneralTransactionRequest expenseRequest;
    private GeneralTransactionRequest incomeRequest;

    @BeforeEach
    void setUp() {
        transactionId = UUID.randomUUID();
        mockTransaction = mock(Transaction.class);
        expenseRequest = new GeneralTransactionRequest("Spesa ufficio", new BigDecimal("150.00"), TODAY);
        incomeRequest = new GeneralTransactionRequest("Consulenza", new BigDecimal("500.00"), TODAY);
    }

    @Test
    void getTransactions_Returns200AndList() {
        LocalDate dateFrom = TODAY.minusDays(10);
        LocalDate dateTo = TODAY;
        when(transactionQueries.getTransactions(dateFrom, dateTo, TransactionType.OUT, SortOrder.DESC))
                .thenReturn(List.of(mockTransaction));

        Response response = transactionController.getTransactions(dateFrom.toString(), dateTo.toString(),
                TransactionType.OUT, SortOrder.DESC);

        assertEquals(200, response.getStatus());
        assertEquals(1, ((List<?>) response.getEntity()).size());
        verify(transactionQueries).getTransactions(dateFrom, dateTo, TransactionType.OUT, SortOrder.DESC);
    }

    @Test
    void getTransactionById_Returns200AndTransaction() {
        when(transactionQueries.getTransactionById(transactionId)).thenReturn(mockTransaction);

        Response response = transactionController.getTransactionById(transactionId);

        assertEquals(200, response.getStatus());
        assertNotNull(response.getEntity());
        assertInstanceOf(TransactionResponse.class, response.getEntity());
        verify(transactionQueries).getTransactionById(transactionId);
    }

    @Test
    void getSummary_Returns200AndMapWithTotals() {
        LocalDate dateFrom = TODAY.minusDays(10);
        LocalDate dateTo = TODAY;

        when(transactionQueries.getSumOfIncomes(dateFrom, dateTo)).thenReturn(new BigDecimal("1000.00"));
        when(transactionQueries.getSumOfExpenses(dateFrom, dateTo)).thenReturn(new BigDecimal("200.00"));

        Response response = transactionController.getSummary(dateFrom.toString(), dateTo.toString());

        assertEquals(200, response.getStatus());
        Map<?, ?> entity = (Map<?, ?>) response.getEntity();
        assertEquals(new BigDecimal("1000.00"), entity.get("totalIncomes"));
        assertEquals(new BigDecimal("200.00"), entity.get("totalExpenses"));
        assertEquals(new BigDecimal("800.00"), entity.get("balance"));
    }

    @Test
    void createGeneralExpense_Returns201AndLocationHeader() {
        when(mockTransaction.getId()).thenReturn(transactionId);
        when(transactionCreation.createGeneralExpense(expenseRequest.reason(), expenseRequest.amount(),
                expenseRequest.date()))
                .thenReturn(mockTransaction);

        Response response = transactionController.createGeneralExpense(expenseRequest);

        assertEquals(201, response.getStatus());
        assertNotNull(response.getEntity());

        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/transactions/" + transactionId));
    }

    @Test
    void createGeneralIncome_Returns201AndLocationHeader() {
        when(mockTransaction.getId()).thenReturn(transactionId);
        when(transactionCreation.createGeneralIncome(incomeRequest.reason(), incomeRequest.amount(),
                incomeRequest.date())).thenReturn(mockTransaction);

        Response response = transactionController.createGeneralIncome(incomeRequest);

        assertEquals(201, response.getStatus());
        assertNotNull(response.getEntity());

        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/transactions/" + transactionId));
    }
}