package com.autosalone.application.ports.driving.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;

public interface ForGettingTransactions {

    public Transaction getTransactionById(UUID id);

    public List<Transaction> getTransactions(LocalDate dateFrom, LocalDate dateTo, TransactionType type,
            SortOrder sortOrder);

    public List<Transaction> getExpensesByVehicleId(UUID vehicleId);

    public BigDecimal getSumOfIncomes(LocalDate dateFrom, LocalDate dateTo);

    public BigDecimal getSumOfExpenses(LocalDate dateFrom, LocalDate dateTo);
}