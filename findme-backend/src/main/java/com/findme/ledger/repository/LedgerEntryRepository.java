package com.findme.ledger.repository;

import com.findme.ledger.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {
    boolean existsByBranchLedgerIdAndReferenceTypeAndReferenceIdAndEntryType(
            UUID branchLedgerId, String referenceType, UUID referenceId, String entryType);
}
