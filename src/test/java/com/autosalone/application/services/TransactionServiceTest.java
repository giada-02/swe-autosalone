package com.autosalone.application.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.application.ports.driven.ForStoringTransactions;
import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Mock
    private ForStoringTransactions transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    private UUID transactionId;
    private UUID vehicleId;
    private Transaction mockTransaction;

    @BeforeEach
    void setUp() {
        transactionId = UUID.randomUUID();
        vehicleId = UUID.randomUUID();
        mockTransaction = mock(Transaction.class);
    }

    // read

    @Test
    void getTransactionById_Success() {
        when(transactionRepository.getTransactionById(transactionId)).thenReturn(mockTransaction);
        Transaction transaction = transactionService.getTransactionById(transactionId);
        assertNotNull(transaction);
    }

    @Test
    void getTransactions_Success() {
        LocalDate from = TODAY.minusDays(30);
        LocalDate to = TODAY;
        when(transactionRepository.findTransactions(from, to, TransactionType.IN, SortOrder.DESC))
                .thenReturn(List.of(mockTransaction));

        List<Transaction> transactions = transactionService.getTransactions(from, to, TransactionType.IN,
                SortOrder.DESC);

        assertEquals(1, transactions.size());
        verify(transactionRepository).findTransactions(from, to, TransactionType.IN, SortOrder.DESC);
    }

    @Test
    void getExpensesByVehicleId_Success() {
        when(transactionRepository.findAllExpenses(vehicleId)).thenReturn(List.of(mockTransaction));

        List<Transaction> expenses = transactionService.getExpensesByVehicleId(vehicleId);

        assertEquals(1, expenses.size());
        verify(transactionRepository).findAllExpenses(vehicleId);
    }

    @Test
    void getSumOfIncomes_Success() {
        LocalDate from = TODAY.minusDays(10);
        LocalDate to = TODAY;
        BigDecimal expectedSum = BigDecimal.valueOf(5000);

        when(transactionRepository.sumInTransactions(from, to)).thenReturn(expectedSum);

        BigDecimal result = transactionService.getSumOfIncomes(from, to);

        assertEquals(expectedSum, result);
        verify(transactionRepository).sumInTransactions(from, to);
    }

    @Test
    void getSumOfExpenses_Success() {
        LocalDate from = TODAY.minusDays(10);
        LocalDate to = TODAY;
        BigDecimal expectedSum = BigDecimal.valueOf(1500);

        when(transactionRepository.sumOutTransactions(from, to)).thenReturn(expectedSum);

        BigDecimal result = transactionService.getSumOfExpenses(from, to);

        assertEquals(expectedSum, result);
        verify(transactionRepository).sumOutTransactions(from, to);
    }

    // write

    @Test
    void createGeneralExpense_Success() {
        String reason = "Bolletta Luce";
        BigDecimal amount = BigDecimal.valueOf(250.50);

        Transaction generalExpense = transactionService.createGeneralExpense(reason, amount, TODAY);

        assertNotNull(generalExpense);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void createGeneralIncome_Success() {
        String reason = "Rimborso Fiscale";
        BigDecimal amount = BigDecimal.valueOf(1000.00);

        Transaction generalIncome = transactionService.createGeneralIncome(reason, amount, TODAY);

        assertNotNull(generalIncome);
        verify(transactionRepository).save(any(Transaction.class));
    }
}