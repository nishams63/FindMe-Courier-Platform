package com.findme.ledger.repository;

import com.findme.ledger.entity.AccountingEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AccountingEntryRepository extends JpaRepository<AccountingEntry, UUID> {
}
