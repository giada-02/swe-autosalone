package com.autosalone.application.ports.driving.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.ContractUpdateInput;
import com.autosalone.domain.models.Contract;

public interface ForManagingContracts {

    public Contract addContract(UUID vehicleId, UUID customerId, LocalDate today);

    public Contract createContractFromQuotation(UUID quotationId, LocalDate today);

    public Contract confirmContract(UUID contractId, BigDecimal depositAmount, LocalDate depositDate, LocalDate today);

    public Contract completeContract(UUID contractId, LocalDate today);

    public Contract cancelContract(UUID contractId, String reason);

    public Contract archiveContract(UUID contractId, LocalDate today);

    public Contract unarchiveContract(UUID contractId);

    public Contract updateContract(UUID contractId, ContractUpdateInput input);
}