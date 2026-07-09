package com.findme.settlement.entity;

import com.findme.common.BaseEntity;
import com.findme.company.entity.Company;
import com.findme.parcel.entity.Parcel;
import com.findme.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "settlements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettlementTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parcel_id")
    private Parcel parcel;

    @Column(name = "reference_id", nullable = false, unique = true, length = 50)
    private String referenceNumber;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "settlement_type", nullable = false, length = 30)
    private SettlementType settlementType;

    @Column(name = "from_entity_type", nullable = false, length = 20)
    private String fromEntityType;

    @Column(name = "from_entity_id", nullable = false)
    private UUID fromEntityId;

    @Column(name = "to_entity_type", nullable = false, length = 20)
    private String toEntityType;

    @Column(name = "to_entity_id", nullable = false)
    private UUID toEntityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SettlementStatus status;

    @Column(name = "proof_url", length = 500)
    private String proofUrl;

    @Column(length = 500)
    private String remarks;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @Column(name = "settled_at")
    private Instant settledAt;
}
