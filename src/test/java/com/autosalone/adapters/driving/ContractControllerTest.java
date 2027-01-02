package com.autosalone.adapters.driving;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.autosalone.adapters.driving.dtos.requests.CatalogItemIdsRequest;
import com.autosalone.adapters.driving.dtos.requests.CatalogItemPriceUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.ContractCancelRequest;
import com.autosalone.adapters.driving.dtos.requests.ContractConfirmRequest;
import com.autosalone.adapters.driving.dtos.requests.ContractUpdateRequest;
import com.autosalone.adapters.driving.dtos.requests.PaymentRecordRequest;
import com.autosalone.adapters.driving.dtos.requests.SalesDocumentCreateRequest;
import com.autosalone.adapters.driving.dtos.responses.ContractCustomerResponse;
import com.autosalone.adapters.driving.dtos.responses.ContractResponse;
import com.autosalone.application.exceptions.ForbiddenException;
import com.autosalone.application.ports.driving.contract.ForGettingContracts;
import com.autosalone.application.ports.driving.contract.ForManagingContractItems;
import com.autosalone.application.ports.driving.contract.ForManagingContractTransactions;
import com.autosalone.application.ports.driving.contract.ForManagingContracts;
import com.autosalone.config.ClockProducer;
import com.autosalone.domain.enums.ContractStatus;
import com.autosalone.domain.models.Contract;
import com.autosalone.domain.models.Customer;
import com.autosalone.domain.models.Transaction;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@ExtendWith(MockitoExtension.class)
class ContractControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 9, 15);

    @Spy
    private Clock clock = Clock.fixed(TODAY.atTime(12, 0).atZone(ClockProducer.TIME_ZONE_ID).toInstant(),
            ClockProducer.TIME_ZONE_ID);

    @Mock
    private ForGettingContracts contractQueries;

    @Mock
    private ForManagingContracts contractManager;

    @Mock
    private ForManagingContractTransactions contractTransactions;

    @Mock
    private ForManagingContractItems contractItems;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Principal principal;

    @InjectMocks
    private ContractController contractController;

    private UUID contractId;
    private UUID quotationId;
    private UUID vehicleId;
    private UUID customerId;
    private UUID transactionId;
    private UUID itemId;

    private Contract mockContract;
    private Transaction mockTransaction;

    @BeforeEach
    void setUp() {
        contractId = UUID.randomUUID();
        quotationId = UUID.randomUUID();
        vehicleId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        itemId = UUID.randomUUID();
        transactionId = UUID.randomUUID();

        mockContract = mock(Contract.class);
        mockTransaction = mock(Transaction.class);
    }

    @Test
    void getContracts_AsOwner_Returns200AndList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        List<ContractStatus> statusList = List.of(ContractStatus.DRAFT, ContractStatus.CONFIRMED);
        when(contractQueries.getContracts(TODAY, TODAY, false, vehicleId, customerId, statusList))
                .thenReturn(List.of(mockContract));

        Response response = contractController.getContracts(TODAY.toString(), TODAY.toString(), false, vehicleId,
                customerId, statusList);

        assertEquals(200, response.getStatus());

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(ContractResponse.class, body.get(0));

        verify(contractQueries).getContracts(TODAY, TODAY, false, vehicleId, customerId, statusList);
    }

    @Test
    void getContracts_AsCustomer_EmptyStatusList_UsesDefaults() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        List<ContractStatus> statusList = List.of(ContractStatus.CONFIRMED, ContractStatus.COMPLETED,
                ContractStatus.CANCELED, ContractStatus.VOIDED);

        when(contractQueries.getContracts(TODAY, TODAY, false, vehicleId, customerId, statusList))
                .thenReturn(List.of(mockContract));

        Response response = contractController.getContracts(TODAY.toString(), TODAY.toString(), false, vehicleId, null,
                List.of());

        assertEquals(200, response.getStatus());

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(ContractCustomerResponse.class, body.get(0));

        verify(contractQueries).getContracts(TODAY, TODAY, false, vehicleId, customerId, statusList);
    }

    @Test
    void getContracts_AsCustomer_RemovesDraftFromStatusList() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        List<ContractStatus> statusList = List.of(ContractStatus.DRAFT, ContractStatus.CONFIRMED);
        List<ContractStatus> expectedStatusList = List.of(ContractStatus.CONFIRMED);

        when(contractQueries.getContracts(TODAY, TODAY, false, vehicleId, customerId, expectedStatusList))
                .thenReturn(List.of(mockContract));

        Response response = contractController.getContracts(TODAY.toString(), TODAY.toString(), false, vehicleId, null,
                statusList);

        List<?> body = (List<?>) response.getEntity();
        assertEquals(1, body.size());
        assertInstanceOf(ContractCustomerResponse.class, body.get(0));

        verify(contractQueries).getContracts(TODAY, TODAY, false, vehicleId, customerId, expectedStatusList);
    }

    @Test
    void getContractById_AsOwner_Returns200AndContract() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(false);
        when(contractQueries.getContractById(contractId)).thenReturn(mockContract);

        Response response = contractController.getContractById(contractId);

        assertEquals(200, response.getStatus());
        assertInstanceOf(ContractResponse.class, response.getEntity());
        verify(contractQueries).getContractById(contractId);
    }

    @Test
    void getContractById_AsCustomer_Returns200AndContract() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(contractQueries.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getCustomer()).thenReturn(mock(Customer.class));
        when(mockContract.getCustomer().getId()).thenReturn(customerId);
        when(mockContract.getStatus()).thenReturn(ContractStatus.COMPLETED);

        Response response = contractController.getContractById(contractId);

        assertEquals(200, response.getStatus());
        assertInstanceOf(ContractCustomerResponse.class, response.getEntity());
    }

    @Test
    void getContractById_AsCustomer_WhenNotOwned_ThrowsForbiddenException() {
        UUID anotherCustomerId = UUID.randomUUID();
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(contractQueries.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getCustomer()).thenReturn(mock(Customer.class));
        when(mockContract.getCustomer().getId()).thenReturn(anotherCustomerId);

        assertThrows(ForbiddenException.class, () -> contractController.getContractById(contractId));

        verify(contractQueries).getContractById(contractId);
    }

    @Test
    void getContractById_AsCustomer_WhenStatusDraft_ThrowsForbiddenException() {
        when(securityContext.isUserInRole("CUSTOMER")).thenReturn(true);
        when(securityContext.getUserPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn(customerId.toString());

        when(contractQueries.getContractById(contractId)).thenReturn(mockContract);
        when(mockContract.getCustomer()).thenReturn(mock(Customer.class));
        when(mockContract.getCustomer().getId()).thenReturn(customerId);
        when(mockContract.getStatus()).thenReturn(ContractStatus.DRAFT);

        assertThrows(ForbiddenException.class, () -> contractController.getContractById(contractId));
    }

    @Test
    void addContract_Returns201AndLocationHeader() {
        SalesDocumentCreateRequest request = new SalesDocumentCreateRequest(vehicleId, customerId);
        when(contractManager.addContract(vehicleId, customerId, TODAY)).thenReturn(mockContract);
        when(mockContract.getId()).thenReturn(contractId);

        Response response = contractController.addContract(request);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/contracts/" + contractId));
    }

    @Test
    void createContractFromQuotation_Returns201AndLocationHeader() {
        when(contractManager.createContractFromQuotation(quotationId, TODAY)).thenReturn(mockContract);
        when(mockContract.getId()).thenReturn(contractId);

        Response response = contractController.createContractFromQuotation(quotationId);

        assertEquals(201, response.getStatus());
        URI location = response.getLocation();
        assertNotNull(location);
        assertTrue(location.toString().endsWith("/contracts/" + contractId));
    }

    @Test
    void updateContract_Returns200() {
        ContractUpdateRequest request = new ContractUpdateRequest(TODAY, TODAY, vehicleId, customerId, BigDecimal.ZERO,
                "Pub", "Int", BigDecimal.TEN, null, null);
        when(contractManager.updateContract(contractId, request.toInput())).thenReturn(mockContract);

        Response response = contractController.updateContract(contractId, request);

        assertEquals(200, response.getStatus());
        verify(contractManager).updateContract(contractId, request.toInput());
    }

    @Test
    void confirmContract_Returns200() {
        ContractConfirmRequest request = new ContractConfirmRequest(BigDecimal.TEN, TODAY);
        when(contractManager.confirmContract(contractId, BigDecimal.TEN, TODAY, TODAY)).thenReturn(mockContract);
        Response response = contractController.confirmContract(contractId, request);
        assertEquals(200, response.getStatus());
        verify(contractManager).confirmContract(contractId, BigDecimal.TEN, TODAY, TODAY);
    }

    @Test
    void completeContract_Returns200() {
        when(contractManager.completeContract(contractId, TODAY)).thenReturn(mockContract);
        Response response = contractController.completeContract(contractId);
        assertEquals(200, response.getStatus());
        verify(contractManager).completeContract(contractId, TODAY);
    }

    @Test
    void cancelContract_Returns200() {
        String cancelationReason = "Ritirato dal cliente";
        when(contractManager.cancelContract(contractId, cancelationReason)).thenReturn(mockContract);
        Response response = contractController.cancelContract(contractId, new ContractCancelRequest(cancelationReason));
        assertEquals(200, response.getStatus());
        verify(contractManager).cancelContract(contractId, cancelationReason);
    }

    @Test
    void archiveContract_Returns200() {
        when(contractManager.archiveContract(contractId, TODAY)).thenReturn(mockContract);
        Response response = contractController.archiveContract(contractId);
        assertEquals(200, response.getStatus());
        verify(contractManager).archiveContract(contractId, TODAY);
    }

    @Test
    void unarchiveContract_Returns200() {
        when(contractManager.unarchiveContract(contractId)).thenReturn(mockContract);
        Response response = contractController.unarchiveContract(contractId);
        assertEquals(200, response.getStatus());
        verify(contractManager).unarchiveContract(contractId);
    }

    // payments

    @Test
    void addPaymentToContract_Returns201AndLocationHeader() {
        when(mockTransaction.getId()).thenReturn(transactionId);
        PaymentRecordRequest request = new PaymentRecordRequest("Acconto", BigDecimal.TEN, TODAY);
        when(contractTransactions.addPaymentToContract(contractId, "Acconto", BigDecimal.TEN, TODAY))
                .thenReturn(mockTransaction);

        Response response = contractController.addPaymentToContract(contractId, request);

        assertEquals(201, response.getStatus());
        assertTrue(response.getLocation().toString().endsWith("/transactions/" + transactionId));
    }

    @Test
    void addRefundToContract_Returns201AndLocationHeader() {
        when(mockTransaction.getId()).thenReturn(transactionId);
        PaymentRecordRequest request = new PaymentRecordRequest("Rimborso", BigDecimal.TEN, TODAY);
        when(contractTransactions.addRefundToContract(contractId, "Rimborso", BigDecimal.TEN, TODAY))
                .thenReturn(mockTransaction);

        Response response = contractController.addRefundToContract(contractId, request);

        assertEquals(201, response.getStatus());
        assertTrue(response.getLocation().toString().endsWith("/transactions/" + transactionId));
    }

    // items

    @Test
    void addItemsToContract_Returns200() {
        CatalogItemIdsRequest request = new CatalogItemIdsRequest(Set.of(itemId));
        when(contractItems.addItemsToContract(contractId, Set.of(itemId))).thenReturn(mockContract);

        Response response = contractController.addItemsToContract(contractId, request);

        assertEquals(200, response.getStatus());
        verify(contractItems).addItemsToContract(contractId, Set.of(itemId));
    }

    @Test
    void updateAppliedItemPrice_Returns200() {
        CatalogItemPriceUpdateRequest request = new CatalogItemPriceUpdateRequest(BigDecimal.TEN);
        when(contractItems.updateAppliedItemPrice(contractId, itemId, BigDecimal.TEN)).thenReturn(mockContract);

        Response response = contractController.updateAppliedItemPrice(contractId, itemId, request);

        assertEquals(200, response.getStatus());
        verify(contractItems).updateAppliedItemPrice(contractId, itemId, BigDecimal.TEN);
    }

    @Test
    void removeItemsFromContract_Returns200() {
        CatalogItemIdsRequest request = new CatalogItemIdsRequest(Set.of(itemId));
        when(contractItems.removeItemsFromContract(contractId, Set.of(itemId))).thenReturn(mockContract);

        Response response = contractController.removeItemsFromContract(contractId, request);

        assertEquals(200, response.getStatus());
        verify(contractItems).removeItemsFromContract(contractId, Set.of(itemId));
    }
}