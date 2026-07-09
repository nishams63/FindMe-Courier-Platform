package com.findme.settlement.dto;

import com.findme.settlement.entity.SettlementStatus;
import com.findme.settlement.entity.SettlementType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class SettlementTransactionDto {
    private UUID id;
    private UUID parcelId;
    private String referenceNumber;
    private BigDecimal amount;
    private SettlementType settlementType;
    private String fromEntityType;
    private UUID fromEntityId;
    private String toEntityType;
    private UUID toEntityId;
    private SettlementStatus status;
    private String proofUrl;
    private String remarks;
    private UUID approvedBy;
    private Instant settledAt;
    private Instant createdAt;
}
