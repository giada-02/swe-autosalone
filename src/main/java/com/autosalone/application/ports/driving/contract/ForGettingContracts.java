package com.autosalone.application.ports.driving.contract;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.models.Contract;

public interface ForGettingContracts {

    public Contract getContractById(UUID id);

    public List<Contract> getContracts(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived,
            UUID vehicleId, UUID customerId, List<ContractStatus> statusList);
}