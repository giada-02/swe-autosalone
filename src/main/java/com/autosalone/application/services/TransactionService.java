package com.autosalone.application.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.application.ports.driven.ForStoringTransactions;
import com.autosalone.application.ports.driving.transaction.ForCreatingTransactions;
import com.autosalone.application.ports.driving.transaction.ForGettingTransactions;
import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.TransactionFactory;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TransactionService implements ForGettingTransactions, ForCreatingTransactions {

    @Inject
    private ForStoringTransactions transactionRepository;

    // read

    @Override
    public Transaction getTransactionById(UUID id) {
        return transactionRepository.getTransactionById(id);
    }

    @Override
    public List<Transaction> getTransactions(LocalDate dateFrom, LocalDate dateTo, TransactionType type,
            SortOrder sortOrder) {
        return transactionRepository.findTransactions(dateFrom, dateTo, type, sortOrder);
    }

    @Override
    public List<Transaction> getExpensesByVehicleId(UUID vehicleId) {
        return transactionRepository.findAllExpenses(vehicleId);
    }

    @Override
    public BigDecimal getSumOfIncomes(LocalDate dateFrom, LocalDate dateTo) {
        return transactionRepository.sumInTransactions(dateFrom, dateTo);
    }

    @Override
    public BigDecimal getSumOfExpenses(LocalDate dateFrom, LocalDate dateTo) {
        return transactionRepository.sumOutTransactions(dateFrom, dateTo);
    }

    // write

    @Override
    @Transactional
    public Transaction createGeneralExpense(String reason, BigDecimal amount, LocalDate date) {
        Transaction generalExpense = TransactionFactory.createGeneralExpense(reason, amount, date);
        transactionRepository.save(generalExpense);
        return generalExpense;
    }

    @Override
    @Transactional
    public Transaction createGeneralIncome(String reason, BigDecimal amount, LocalDate date) {
        Transaction generalIncome = TransactionFactory.createGeneralIncome(reason, amount, date);
        transactionRepository.save(generalIncome);
        return generalIncome;
    }
}