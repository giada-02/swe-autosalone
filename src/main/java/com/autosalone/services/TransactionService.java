package com.autosalone.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.adapters.in.dtos.responses.ExpenseResponse;
import com.autosalone.adapters.in.dtos.responses.TransactionResponse;
import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.enums.SortOrder;
import com.autosalone.domain.enums.TransactionType;
import com.autosalone.domain.models.Transaction;
import com.autosalone.domain.models.TransactionFactory;
import com.autosalone.repositories.TransactionRepository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TransactionService {

    @Inject
    private TransactionRepository transactionRepository;

    // read

    public Transaction getTransactionById(UUID id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found of id: " + id));
    }

    public TransactionResponse getTransactionResponseById(UUID id) {
        Transaction transaction = getTransactionById(id);
        return TransactionResponse.fromEntity(transaction);
    }

    public List<TransactionResponse> getTransactions(LocalDate dateFrom,
            LocalDate dateTo,
            TransactionType type,
            SortOrder sortOrder) {
        return transactionRepository.findTransactions(dateFrom, dateTo, type, sortOrder)
                .stream().map(TransactionResponse::fromEntity).toList();
    }

    public List<ExpenseResponse> getExpensesByVehicleId(UUID vehicleId) {
        return transactionRepository.findAllExpenses(vehicleId).stream().map(ExpenseResponse::fromEntity).toList();
    }

    public List<TransactionResponse> getPaymentsByContractId(UUID contractId) {
        return transactionRepository.findAllPayments(contractId).stream().map(TransactionResponse::fromEntity).toList();
    }

    public BigDecimal getSumOfIncomes(LocalDate dateFrom, LocalDate dateTo) {
        return transactionRepository.sumInTransactions(dateFrom, dateTo);
    }

    public BigDecimal getSumOfExpenses(LocalDate dateFrom, LocalDate dateTo) {
        return transactionRepository.sumOutTransactions(dateFrom, dateTo);
    }

    // write

    @Transactional
    public TransactionResponse createGeneralExpense(String reason, BigDecimal amount, LocalDate date) {
        Transaction generalExpense = TransactionFactory.createGeneralExpense(reason, amount, date);

        transactionRepository.save(generalExpense);

        return TransactionResponse.fromEntity(generalExpense);
    }

    @Transactional
    public TransactionResponse createGeneralIncome(String reason, BigDecimal amount, LocalDate date) {
        Transaction generalIncome = TransactionFactory.createGeneralIncome(reason, amount, date);

        transactionRepository.save(generalIncome);

        return TransactionResponse.fromEntity(generalIncome);
    }
}
