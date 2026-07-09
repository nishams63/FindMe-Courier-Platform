package com.findme.ledger.repository;

import com.findme.ledger.entity.BranchLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BranchLedgerRepository extends JpaRepository<BranchLedger, UUID> {
    Optional<BranchLedger> findByBranchIdAndLedgerDate(UUID branchId, LocalDate ledgerDate);
    
    Optional<BranchLedger> findFirstByBranchIdAndLedgerDateLessThanOrderByLedgerDateDesc(UUID branchId, LocalDate ledgerDate);
}
