package com.autosalone.application.ports.out;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;

public interface ForStoringTransactions {

    public Optional<Transaction> findById(UUID id);

    public default Transaction getTransactionById(UUID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException("Transaction not found of id: " + id));
    }

    public List<Transaction> findTransactions(LocalDate dateFrom, LocalDate dateTo, TransactionType type,
            SortOrder sortOrder);

    public List<Transaction> findAllExpenses(UUID vehicleId);

    public List<Transaction> findAllPayments(UUID contractId);

    public BigDecimal sumInTransactions(LocalDate dateFrom, LocalDate dateTo);

    public BigDecimal sumOutTransactions(LocalDate dateFrom, LocalDate dateTo);

    public Transaction save(Transaction transaction);
}
