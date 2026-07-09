package com.findme.ledger.entity;

import com.findme.branch.entity.Branch;
import com.findme.company.entity.Company;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "branch_ledgers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BranchLedger {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "ledger_date", nullable = false)
    private LocalDate ledgerDate;

    @Builder.Default
    @Column(name = "opening_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cod_collected", nullable = false, precision = 14, scale = 2)
    private BigDecimal codCollected = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "topay_collected", nullable = false, precision = 14, scale = 2)
    private BigDecimal topayCollected = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "amount_received", nullable = false, precision = 14, scale = 2)
    private BigDecimal amountReceived = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "amount_sent", nullable = false, precision = 14, scale = 2)
    private BigDecimal amountSent = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "closing_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal closingBalance = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "is_closed", nullable = false)
    private boolean closed = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
