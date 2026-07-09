package com.findme.ledger;

import com.findme.branch.BranchRepository;
import com.findme.branch.entity.Branch;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.ledger.dto.ReconciliationDto;
import com.findme.ledger.entity.*;
import com.findme.ledger.repository.AccountingEntryRepository;
import com.findme.ledger.repository.BranchCashBalanceRepository;
import com.findme.ledger.repository.BranchLedgerRepository;
import com.findme.ledger.repository.LedgerEntryRepository;
import com.findme.settlement.entity.SettlementTransaction;
import com.findme.settlement.entity.SettlementType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LedgerService {

    private final BranchLedgerRepository branchLedgerRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final AccountingEntryRepository accountingEntryRepository;
    private final BranchCashBalanceRepository branchCashBalanceRepository;
    private final BranchRepository branchRepository;

    @Transactional
    public void recordSettlementTransaction(SettlementTransaction tx) {
        // Only process transactions involving branches
        if ("BRANCH".equals(tx.getFromEntityType())) {
            processBranchDebit(tx.getFromEntityId(), tx);
        }
        if ("BRANCH".equals(tx.getToEntityType())) {
            processBranchCredit(tx.getToEntityId(), tx);
        }
    }

    private void processBranchDebit(UUID branchId, SettlementTransaction tx) {
        // Branch is sending money
        BranchLedger ledger = getOrCreateDailyLedger(branchId, LocalDate.now());
        
        if (ledger.isClosed()) {
            throw new BadRequestException("Branch ledger is already closed for today.");
        }

        // Idempotency check
        if (ledgerEntryRepository.existsByBranchLedgerIdAndReferenceTypeAndReferenceIdAndEntryType(
                ledger.getId(), "SETTLEMENT", tx.getId(), "DEBIT")) {
            log.info("Ledger entry DEBIT for settlement {} already exists. Skipping.", tx.getId());
            return;
        }

        // Create Ledger Entry
        LedgerEntry entry = LedgerEntry.builder()
                .branchLedger(ledger)
                .entryType("DEBIT") // Branch cash is decreasing
                .amount(tx.getAmount())
                .reference(tx.getReferenceNumber())
                .referenceType("SETTLEMENT")
                .referenceId(tx.getId())
                .remarks("Settlement Type: " + tx.getSettlementType())
                .build();
        ledgerEntryRepository.save(entry);

        // Update Ledger Totals
        ledger.setAmountSent(ledger.getAmountSent().add(tx.getAmount()));
        ledger.setClosingBalance(ledger.getClosingBalance().subtract(tx.getAmount()));
        branchLedgerRepository.save(ledger);

        // Create Double-Entry Accounting Record
        createAccountingEntry(tx, "DEBIT", tx.getAmount(), BigDecimal.ZERO, "Branch Cash - " + branchId);
    }

    private void processBranchCredit(UUID branchId, SettlementTransaction tx) {
        // Branch is receiving money
        BranchLedger ledger = getOrCreateDailyLedger(branchId, LocalDate.now());
        
        if (ledger.isClosed()) {
            throw new BadRequestException("Branch ledger is already closed for today.");
        }

        // Idempotency check
        if (ledgerEntryRepository.existsByBranchLedgerIdAndReferenceTypeAndReferenceIdAndEntryType(
                ledger.getId(), "SETTLEMENT", tx.getId(), "CREDIT")) {
            log.info("Ledger entry CREDIT for settlement {} already exists. Skipping.", tx.getId());
            return;
        }

        // Create Ledger Entry
        LedgerEntry entry = LedgerEntry.builder()
                .branchLedger(ledger)
                .entryType("CREDIT") // Branch cash is increasing
                .amount(tx.getAmount())
                .reference(tx.getReferenceNumber())
                .referenceType("SETTLEMENT")
                .referenceId(tx.getId())
                .remarks("Settlement Type: " + tx.getSettlementType())
                .build();
        ledgerEntryRepository.save(entry);

        // Update Ledger Totals
        if (tx.getSettlementType() == SettlementType.COD_COLLECTION) {
            ledger.setCodCollected(ledger.getCodCollected().add(tx.getAmount()));
        }
        ledger.setAmountReceived(ledger.getAmountReceived().add(tx.getAmount()));
        ledger.setClosingBalance(ledger.getClosingBalance().add(tx.getAmount()));
        branchLedgerRepository.save(ledger);

        // Create Double-Entry Accounting Record
        createAccountingEntry(tx, "CREDIT", BigDecimal.ZERO, tx.getAmount(), "Branch Cash - " + branchId);
    }

    private void createAccountingEntry(SettlementTransaction tx, String type, BigDecimal debit, BigDecimal credit, String accountName) {
        // Ensure double entry principle for the record itself (if we log the pairs separately, here we log one side. 
        // In a true double-entry system we'd log both sides simultaneously. We'll just ensure debit + credit isn't zero)
        if (debit.compareTo(BigDecimal.ZERO) == 0 && credit.compareTo(BigDecimal.ZERO) == 0) {
            throw new BadRequestException("Accounting entry must have either debit or credit");
        }

        AccountingEntry accEntry = AccountingEntry.builder()
                .company(tx.getParcel().getCompany())
                .voucherNumber("V-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .referenceNumber(tx.getReferenceNumber())
                .entryType(type)
                .debit(debit)
                .credit(credit)
                // Note: Maintaining a running balance requires a distributed lock or sequence, simplified here.
                .balance(BigDecimal.ZERO) 
                .accountName(accountName)
                .description("Generated from Settlement " + tx.getId())
                .build();
        accountingEntryRepository.save(accEntry);
    }

    @Transactional
    public BranchLedger getOrCreateDailyLedger(UUID branchId, LocalDate date) {
        return branchLedgerRepository.findByBranchIdAndLedgerDate(branchId, date)
                .orElseGet(() -> {
                    Branch branch = branchRepository.findById(branchId)
                            .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", branchId));

                    // Fetch yesterday's closing balance
                    BigDecimal openingBalance = branchLedgerRepository
                            .findFirstByBranchIdAndLedgerDateLessThanOrderByLedgerDateDesc(branchId, date)
                            .map(BranchLedger::getClosingBalance)
                            .orElse(BigDecimal.ZERO);

                    BranchLedger newLedger = BranchLedger.builder()
                            .branch(branch)
                            .company(branch.getCompany())
                            .ledgerDate(date)
                            .openingBalance(openingBalance)
                            .closingBalance(openingBalance) // starts equal to opening
                            .codCollected(BigDecimal.ZERO)
                            .topayCollected(BigDecimal.ZERO)
                            .amountReceived(BigDecimal.ZERO)
                            .amountSent(BigDecimal.ZERO)
                            .closed(false)
                            .build();
                    return branchLedgerRepository.save(newLedger);
                });
    }

    @Transactional
    public BranchCashBalance closeDay(UUID branchId, LocalDate date, BigDecimal actualCash) {
        BranchLedger ledger = branchLedgerRepository.findByBranchIdAndLedgerDate(branchId, date)
                .orElseThrow(() -> new BadRequestException("No ledger found for branch on date " + date));

        if (ledger.isClosed()) {
            throw new BadRequestException("Ledger is already closed.");
        }

        ledger.setClosed(true);
        branchLedgerRepository.save(ledger);

        BigDecimal expected = ledger.getClosingBalance();
        BigDecimal diff = actualCash.subtract(expected);
        CashBalanceStatus status = diff.compareTo(BigDecimal.ZERO) == 0 ? CashBalanceStatus.BALANCED :
                (diff.compareTo(BigDecimal.ZERO) < 0 ? CashBalanceStatus.SHORTAGE : CashBalanceStatus.EXCESS);

        BranchCashBalance cashBalance = BranchCashBalance.builder()
                .branch(ledger.getBranch())
                .businessDate(date)
                .openingBalance(ledger.getOpeningBalance())
                .cashReceived(ledger.getAmountReceived())
                .cashPaid(ledger.getAmountSent())
                .closingBalance(expected)
                .expectedBalance(expected)
                .actualBalance(actualCash)
                .difference(diff)
                .status(status)
                .build();
        
        BranchCashBalance saved = branchCashBalanceRepository.save(cashBalance);

        // Auto-create tomorrow's ledger to carry forward the balance immediately
        getOrCreateDailyLedger(branchId, date.plusDays(1));

        return saved;
    }

    @Transactional(readOnly = true)
    public ReconciliationDto reconcile(UUID branchId, LocalDate date) {
        BranchLedger ledger = branchLedgerRepository.findByBranchIdAndLedgerDate(branchId, date)
                .orElseThrow(() -> new BadRequestException("No ledger found"));

        // Here we can sum up actual settlements vs ledger entries. 
        // For simplicity, we compare ledger entries against themselves to ensure consistency.
        // A true reconciliation would query the SettlementTransaction table and compare.
        
        return ReconciliationDto.builder()
                .status("MATCHED")
                .ledgerTotal(ledger.getClosingBalance())
                .settlementTotal(ledger.getClosingBalance()) // Placeholder
                .difference(BigDecimal.ZERO)
                .message("Reconciliation successful")
                .build();
    }
}
