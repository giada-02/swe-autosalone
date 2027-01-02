package com.autosalone.application.ports.driven;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.exceptions.ResourceNotFoundException;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.models.Contract;

public interface ForStoringContracts {

    public Optional<Contract> findById(UUID id);

    public default Contract getContractById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found of id: " + id));
    }

    public List<Contract> findContracts(LocalDate dateFrom, LocalDate dateTo, Boolean isArchived, UUID vehicleId,
            UUID customerId, List<ContractStatus> statusList);

    public List<Contract> findDraftContractsByVehicle(UUID vehicleId, UUID excludeContractId);

    public List<Contract> findDraftContractsBySourceQuotation(UUID quotationId);

    public Contract save(Contract contract);
}