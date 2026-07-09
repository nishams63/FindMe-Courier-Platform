package com.findme.ledger.repository;

import com.findme.ledger.entity.BranchCashBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BranchCashBalanceRepository extends JpaRepository<BranchCashBalance, UUID> {
    Optional<BranchCashBalance> findByBranchIdAndBusinessDate(UUID branchId, LocalDate businessDate);
}
