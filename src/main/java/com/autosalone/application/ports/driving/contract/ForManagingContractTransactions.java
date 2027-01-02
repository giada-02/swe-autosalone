package com.autosalone.application.ports.driving.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.domain.models.Transaction;

public interface ForManagingContractTransactions {

    public Transaction addPaymentToContract(UUID contractId, String paymentDescription, BigDecimal paymentAmount,
            LocalDate paymentDate);

    public Transaction addRefundToContract(UUID contractId, String refundDescription, BigDecimal refundAmount,
            LocalDate refundDate);
}