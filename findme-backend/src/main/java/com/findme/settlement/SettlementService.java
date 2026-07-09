package com.findme.settlement;

import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.ledger.LedgerService;
import com.findme.parcel.entity.Parcel;
import com.findme.security.SecurityUtils;
import com.findme.settlement.dto.SettlementTransactionDto;
import com.findme.settlement.dto.UpdateSettlementStatusRequest;
import com.findme.settlement.entity.SettlementStatus;
import com.findme.settlement.entity.SettlementTransaction;
import com.findme.settlement.entity.SettlementType;
import com.findme.user.UserRepository;
import com.findme.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SettlementService {

    private final SettlementTransactionRepository settlementRepository;
    private final AuditLogService auditLogService;
    private final LedgerService ledgerService;
    private final UserRepository userRepository;

    @Transactional
    public void handleParcelDelivery(Parcel parcel) {
        if (parcel.getCodAmount() == null || parcel.getCodAmount().signum() <= 0) {
            return; // No COD to settle
        }

        UUID companyId = parcel.getCompany().getId();
        UUID agentId = parcel.getDeliveryAgent() != null ? parcel.getDeliveryAgent().getId() : null;
        if (agentId == null) {
            throw new IllegalStateException("Cannot process COD settlement without a delivery agent.");
        }

        // 1. Create Customer -> Agent (Completed)
        SettlementTransaction initialTx = SettlementTransaction.builder()
                .company(parcel.getCompany())
                .parcel(parcel)
                .referenceNumber("SET-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .amount(parcel.getCodAmount())
                .settlementType(SettlementType.COD_COLLECTION)
                .fromEntityType("CUSTOMER")
                .fromEntityId(UUID.randomUUID()) // Dummy ID for customer since it's anonymous/external
                .toEntityType("USER") // Agent
                .toEntityId(agentId)
                .status(SettlementStatus.COMPLETED)
                .settledAt(Instant.now())
                .remarks("Collected COD upon delivery")
                .build();

        initialTx = settlementRepository.save(initialTx);

        auditLogService.log(
                "SETTLEMENT_CREATED",
                "SettlementTransaction",
                initialTx.getId(),
                null,
                Map.of("status", "COMPLETED", "amount", initialTx.getAmount())
        );

        // 2. Generate double-entry ledger for the COD collection
        ledgerService.recordSettlementTransaction(initialTx);

        // 3. Generate the next pending transaction in the chain
        generateNextTransaction(initialTx);
    }

    private void generateNextTransaction(SettlementTransaction currentTx) {
        Parcel parcel = currentTx.getParcel();
        UUID toEntityId = currentTx.getToEntityId();
        String toEntityType = currentTx.getToEntityType();

        String nextFromType = toEntityType;
        UUID nextFromId = toEntityId;
        String nextToType = null;
        UUID nextToId = null;
        SettlementType nextType = null;

        boolean isSameBranch = parcel.getOriginBranch().getId().equals(parcel.getDestinationBranch().getId());
        boolean isSameHub = parcel.getOriginBranch().getHub() != null && parcel.getDestinationBranch().getHub() != null &&
                            parcel.getOriginBranch().getHub().getId().equals(parcel.getDestinationBranch().getHub().getId());

        if ("USER".equals(toEntityType)) {
            // Agent -> Dest Branch
            nextToType = "BRANCH";
            nextToId = parcel.getDestinationBranch().getId();
            nextType = SettlementType.BRANCH_TRANSFER;
        } else if ("BRANCH".equals(toEntityType)) {
            if (toEntityId.equals(parcel.getDestinationBranch().getId())) {
                if (isSameBranch) {
                    // Dest Branch (which is also Source Branch) -> Seller
                    nextToType = "SELLER";
                    nextToId = parcel.getSeller().getId();
                    nextType = SettlementType.SELLER_PAYMENT;
                } else {
                    // Dest Branch -> Dest Hub
                    nextToType = "HUB";
                    if (parcel.getDestinationBranch().getHub() == null) {
                        throw new IllegalStateException("Destination branch has no hub assigned.");
                    }
                    nextToId = parcel.getDestinationBranch().getHub().getId();
                    nextType = SettlementType.HUB_TRANSFER;
                }
            } else if (toEntityId.equals(parcel.getOriginBranch().getId())) {
                // Source Branch -> Seller
                nextToType = "SELLER";
                nextToId = parcel.getSeller().getId();
                nextType = SettlementType.SELLER_PAYMENT;
            }
        } else if ("HUB".equals(toEntityType)) {
            if (parcel.getDestinationBranch().getHub() != null && toEntityId.equals(parcel.getDestinationBranch().getHub().getId())) {
                if (isSameHub) {
                    // Dest Hub (which is also Source Hub) -> Source Branch
                    nextToType = "BRANCH";
                    nextToId = parcel.getOriginBranch().getId();
                    nextType = SettlementType.BRANCH_TRANSFER;
                } else {
                    // Dest Hub -> Source Hub
                    nextToType = "HUB";
                    if (parcel.getOriginBranch().getHub() == null) {
                        throw new IllegalStateException("Origin branch has no hub assigned.");
                    }
                    nextToId = parcel.getOriginBranch().getHub().getId();
                    nextType = SettlementType.HUB_TRANSFER;
                }
            } else if (parcel.getOriginBranch().getHub() != null && toEntityId.equals(parcel.getOriginBranch().getHub().getId())) {
                // Source Hub -> Source Branch
                nextToType = "BRANCH";
                nextToId = parcel.getOriginBranch().getId();
                nextType = SettlementType.BRANCH_TRANSFER;
            }
        }

        if (nextToType != null && nextToId != null) {
            SettlementTransaction nextTx = SettlementTransaction.builder()
                    .company(parcel.getCompany())
                    .parcel(parcel)
                    .referenceNumber("SET-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .amount(currentTx.getAmount())
                    .settlementType(nextType)
                    .fromEntityType(nextFromType)
                    .fromEntityId(nextFromId)
                    .toEntityType(nextToType)
                    .toEntityId(nextToId)
                    .status(SettlementStatus.PENDING)
                    .build();

            nextTx = settlementRepository.save(nextTx);

            auditLogService.log(
                    "SETTLEMENT_CREATED",
                    "SettlementTransaction",
                    nextTx.getId(),
                    null,
                    Map.of("status", "PENDING", "type", nextTx.getSettlementType().name())
            );
        }
    }

    @Transactional
    public SettlementTransactionDto updateStatus(UUID id, UpdateSettlementStatusRequest request) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        SettlementTransaction tx = settlementRepository.findByIdAndCompanyIdAndDeletedFalse(id, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("SettlementTransaction", "id", id));

        SettlementStatus oldStatus = tx.getStatus();
        tx.setStatus(request.getStatus());
        tx.setRemarks(request.getRemarks());
        tx.setProofUrl(request.getProofUrl());

        if (request.getStatus() == SettlementStatus.COMPLETED || request.getStatus() == SettlementStatus.APPROVED) {
            UUID currentUserId = SecurityUtils.getCurrentUserId();
            User currentUser = userRepository.findById(currentUserId).orElse(null);
            tx.setApprovedBy(currentUser);
            if (request.getStatus() == SettlementStatus.COMPLETED) {
                tx.setSettledAt(Instant.now());
            }
        }

        tx = settlementRepository.save(tx);

        auditLogService.log(
                "UPDATE_SETTLEMENT_STATUS",
                "SettlementTransaction",
                tx.getId(),
                Map.of("oldStatus", oldStatus),
                Map.of("newStatus", tx.getStatus())
        );

        if (oldStatus != SettlementStatus.COMPLETED && request.getStatus() == SettlementStatus.COMPLETED) {
            generateNextTransaction(tx);
            ledgerService.recordSettlementTransaction(tx);
        }

        return mapToDto(tx);
    }

    @Transactional(readOnly = true)
    public List<SettlementTransactionDto> getTransactionsByParcel(UUID parcelId) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        return settlementRepository.findByCompanyIdAndParcelIdAndDeletedFalseOrderByCreatedAtAsc(companyId, parcelId)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<SettlementTransactionDto> getTransactionsByStatus(SettlementStatus status) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        return settlementRepository.findByCompanyIdAndStatusAndDeletedFalseOrderByCreatedAtDesc(companyId, status)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SettlementTransactionDto getTransactionById(UUID id) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        SettlementTransaction tx = settlementRepository.findByIdAndCompanyIdAndDeletedFalse(id, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("SettlementTransaction", "id", id));
        return mapToDto(tx);
    }

    private SettlementTransactionDto mapToDto(SettlementTransaction tx) {
        return SettlementTransactionDto.builder()
                .id(tx.getId())
                .parcelId(tx.getParcel() != null ? tx.getParcel().getId() : null)
                .referenceNumber(tx.getReferenceNumber())
                .amount(tx.getAmount())
                .settlementType(tx.getSettlementType())
                .fromEntityType(tx.getFromEntityType())
                .fromEntityId(tx.getFromEntityId())
                .toEntityType(tx.getToEntityType())
                .toEntityId(tx.getToEntityId())
                .status(tx.getStatus())
                .proofUrl(tx.getProofUrl())
                .remarks(tx.getRemarks())
                .approvedBy(tx.getApprovedBy() != null ? tx.getApprovedBy().getId() : null)
                .settledAt(tx.getSettledAt())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}
