package com.autosalone.application.ports.driving.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.autosalone.domain.models.Transaction;

public interface ForCreatingTransactions {

    public Transaction createGeneralExpense(String reason, BigDecimal amount, LocalDate date);

    public Transaction createGeneralIncome(String reason, BigDecimal amount, LocalDate date);
}