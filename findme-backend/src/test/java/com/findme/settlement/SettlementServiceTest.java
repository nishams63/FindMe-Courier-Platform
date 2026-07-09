package com.findme.settlement;

import com.findme.branch.entity.Branch;
import com.findme.common.audit.AuditLogService;
import com.findme.company.entity.Company;
import com.findme.hub.entity.Hub;
import com.findme.ledger.LedgerService;
import com.findme.parcel.entity.Parcel;
import com.findme.settlement.dto.UpdateSettlementStatusRequest;
import com.findme.settlement.entity.SettlementStatus;
import com.findme.settlement.entity.SettlementTransaction;
import com.findme.settlement.entity.SettlementType;
import com.findme.user.UserRepository;
import com.findme.user.entity.User;
import com.findme.seller.entity.Seller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import com.findme.security.UserPrincipal;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SettlementServiceTest {

    @Mock private SettlementTransactionRepository settlementRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private UserRepository userRepository;
    @Mock private LedgerService ledgerService;

    @InjectMocks
    private SettlementService settlementService;

    private Parcel parcel;
    private UUID companyId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        Company company = new Company();
        company.setId(companyId);

        Hub originHub = new Hub();
        originHub.setId(UUID.randomUUID());

        Hub destHub = new Hub();
        destHub.setId(UUID.randomUUID());

        Branch originBranch = new Branch();
        originBranch.setId(UUID.randomUUID());
        originBranch.setHub(originHub);

        Branch destBranch = new Branch();
        destBranch.setId(UUID.randomUUID());
        destBranch.setHub(destHub);

        User agent = new User();
        agent.setId(UUID.randomUUID());

        Seller seller = new Seller();
        seller.setId(UUID.randomUUID());

        parcel = new Parcel();
        parcel.setId(UUID.randomUUID());
        parcel.setCompany(company);
        parcel.setCodAmount(new BigDecimal("100.00"));
        parcel.setOriginBranch(originBranch);
        parcel.setDestinationBranch(destBranch);
        parcel.setDeliveryAgent(agent);
        parcel.setSeller(seller);

        // Setup security context dummy
        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        UserPrincipal principal = mock(UserPrincipal.class);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getPrincipal()).thenReturn(principal);
        lenient().when(principal.getCompanyId()).thenReturn(companyId);
        lenient().when(principal.getUserId()).thenReturn(UUID.randomUUID());
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void testHandleParcelDelivery_CreatesInitialAndNextTransaction() {
        when(settlementRepository.save(any(SettlementTransaction.class))).thenAnswer(i -> {
            SettlementTransaction tx = i.getArgument(0);
            if (tx.getId() == null) {
                tx.setId(UUID.randomUUID());
            }
            return tx;
        });

        settlementService.handleParcelDelivery(parcel);

        ArgumentCaptor<SettlementTransaction> txCaptor = ArgumentCaptor.forClass(SettlementTransaction.class);
        verify(settlementRepository, times(2)).save(txCaptor.capture());

        var savedTxs = txCaptor.getAllValues();
        assertEquals(2, savedTxs.size());

        SettlementTransaction initialTx = savedTxs.get(0);
        assertEquals(SettlementType.COD_COLLECTION, initialTx.getSettlementType());
        assertEquals("CUSTOMER", initialTx.getFromEntityType());
        assertEquals("USER", initialTx.getToEntityType());
        assertEquals(SettlementStatus.COMPLETED, initialTx.getStatus());

        SettlementTransaction nextTx = savedTxs.get(1);
        assertEquals(SettlementType.BRANCH_TRANSFER, nextTx.getSettlementType());
        assertEquals("USER", nextTx.getFromEntityType());
        assertEquals("BRANCH", nextTx.getToEntityType());
        assertEquals(SettlementStatus.PENDING, nextTx.getStatus());
    }

    @Test
    void testUpdateStatus_TriggersNextTransactionWhenCompleted() {
        UUID txId = UUID.randomUUID();
        SettlementTransaction currentTx = SettlementTransaction.builder()
                .parcel(parcel)
                .amount(new BigDecimal("100.00"))
                .fromEntityType("USER")
                .fromEntityId(parcel.getDeliveryAgent().getId())
                .toEntityType("BRANCH")
                .toEntityId(parcel.getDestinationBranch().getId())
                .status(SettlementStatus.PENDING)
                .build();
        currentTx.setId(txId);

        when(settlementRepository.findByIdAndCompanyIdAndDeletedFalse(txId, companyId))
                .thenReturn(Optional.of(currentTx));
        
        when(settlementRepository.save(any(SettlementTransaction.class))).thenAnswer(i -> {
            SettlementTransaction tx = i.getArgument(0);
            if (tx.getId() == null) tx.setId(UUID.randomUUID());
            return tx;
        });

        UpdateSettlementStatusRequest req = new UpdateSettlementStatusRequest();
        req.setStatus(SettlementStatus.COMPLETED);

        settlementService.updateStatus(txId, req);

        // Should save currentTx as COMPLETED, and the new nextTx
        ArgumentCaptor<SettlementTransaction> txCaptor = ArgumentCaptor.forClass(SettlementTransaction.class);
        verify(settlementRepository, times(2)).save(txCaptor.capture());

        var savedTxs = txCaptor.getAllValues();
        SettlementTransaction updatedCurrent = savedTxs.get(0);
        assertEquals(SettlementStatus.COMPLETED, updatedCurrent.getStatus());

        SettlementTransaction nextTx = savedTxs.get(1);
        assertEquals(SettlementType.HUB_TRANSFER, nextTx.getSettlementType());
        assertEquals("BRANCH", nextTx.getFromEntityType());
        assertEquals("HUB", nextTx.getToEntityType());
        assertEquals(parcel.getDestinationBranch().getHub().getId(), nextTx.getToEntityId());
        assertEquals(SettlementStatus.PENDING, nextTx.getStatus());
    }
}
