package com.findme.ledger.entity;

import com.findme.branch.entity.Branch;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "branch_cash_balances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BranchCashBalance {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Builder.Default
    @Column(name = "opening_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cash_received", nullable = false, precision = 14, scale = 2)
    private BigDecimal cashReceived = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "cash_paid", nullable = false, precision = 14, scale = 2)
    private BigDecimal cashPaid = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "closing_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal closingBalance = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "expected_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedBalance = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "actual_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal actualBalance = BigDecimal.ZERO;

    @Builder.Default
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal difference = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CashBalanceStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
