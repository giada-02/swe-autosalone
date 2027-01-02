package com.autosalone.application.ports.driving.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.autosalone.application.inputs.ContractUpdateInput;
import com.autosalone.domain.models.Contract;

public interface ForManagingContracts {

    public Contract addContract(UUID vehicleId, UUID customerId);

    public Contract createContractFromQuotation(UUID quotationId);

    public Contract confirmContract(UUID contractId, BigDecimal depositAmount, LocalDate depositDate);

    public Contract completeContract(UUID contractId);

    public Contract cancelContract(UUID contractId, String reason);

    public Contract archiveContract(UUID contractId);

    public Contract unarchiveContract(UUID contractId);

    public Contract updateContract(UUID contractId, ContractUpdateInput input);
}