package com.findme.ledger;

import com.findme.branch.BranchRepository;
import com.findme.branch.entity.Branch;
import com.findme.common.exception.BadRequestException;
import com.findme.company.entity.Company;
import com.findme.ledger.entity.*;
import com.findme.ledger.repository.AccountingEntryRepository;
import com.findme.ledger.repository.BranchCashBalanceRepository;
import com.findme.ledger.repository.BranchLedgerRepository;
import com.findme.ledger.repository.LedgerEntryRepository;
import com.findme.parcel.entity.Parcel;
import com.findme.settlement.entity.SettlementTransaction;
import com.findme.settlement.entity.SettlementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock private BranchLedgerRepository branchLedgerRepository;
    @Mock private LedgerEntryRepository ledgerEntryRepository;
    @Mock private AccountingEntryRepository accountingEntryRepository;
    @Mock private BranchCashBalanceRepository branchCashBalanceRepository;
    @Mock private BranchRepository branchRepository;

    @InjectMocks
    private LedgerService ledgerService;

    private Branch branch;
    private SettlementTransaction transaction;
    private BranchLedger ledger;

    @BeforeEach
    void setUp() {
        Company company = new Company();
        company.setId(UUID.randomUUID());

        branch = new Branch();
        branch.setId(UUID.randomUUID());
        branch.setCompany(company);

        Parcel parcel = new Parcel();
        parcel.setCompany(company);

        transaction = SettlementTransaction.builder()
                .parcel(parcel)
                .amount(new BigDecimal("100.00"))
                .referenceNumber("SET-12345")
                .settlementType(SettlementType.COD_COLLECTION)
                .fromEntityType("USER")
                .fromEntityId(UUID.randomUUID())
                .toEntityType("BRANCH")
                .toEntityId(branch.getId())
                .build();
        transaction.setId(UUID.randomUUID());

        ledger = BranchLedger.builder()
                .id(UUID.randomUUID())
                .branch(branch)
                .ledgerDate(LocalDate.now())
                .openingBalance(BigDecimal.ZERO)
                .closingBalance(BigDecimal.ZERO)
                .codCollected(BigDecimal.ZERO)
                .amountReceived(BigDecimal.ZERO)
                .amountSent(BigDecimal.ZERO)
                .closed(false)
                .build();
    }

    @Test
    void testRecordSettlementTransaction_BranchReceiving_Success() {
        when(branchLedgerRepository.findByBranchIdAndLedgerDate(eq(branch.getId()), any(LocalDate.class)))
                .thenReturn(Optional.of(ledger));
        
        when(ledgerEntryRepository.existsByBranchLedgerIdAndReferenceTypeAndReferenceIdAndEntryType(
                eq(ledger.getId()), eq("SETTLEMENT"), eq(transaction.getId()), eq("CREDIT")))
                .thenReturn(false);

        ledgerService.recordSettlementTransaction(transaction);

        // Verify LedgerEntry created
        ArgumentCaptor<LedgerEntry> entryCaptor = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(ledgerEntryRepository).save(entryCaptor.capture());
        LedgerEntry savedEntry = entryCaptor.getValue();
        assertEquals("CREDIT", savedEntry.getEntryType());
        assertEquals(new BigDecimal("100.00"), savedEntry.getAmount());

        // Verify BranchLedger updated
        ArgumentCaptor<BranchLedger> ledgerCaptor = ArgumentCaptor.forClass(BranchLedger.class);
        verify(branchLedgerRepository).save(ledgerCaptor.capture());
        BranchLedger savedLedger = ledgerCaptor.getValue();
        assertEquals(new BigDecimal("100.00"), savedLedger.getClosingBalance());
        assertEquals(new BigDecimal("100.00"), savedLedger.getCodCollected());

        // Verify Double-Entry Accounting
        ArgumentCaptor<AccountingEntry> accCaptor = ArgumentCaptor.forClass(AccountingEntry.class);
        verify(accountingEntryRepository).save(accCaptor.capture());
        AccountingEntry accEntry = accCaptor.getValue();
        assertEquals("CREDIT", accEntry.getEntryType());
        assertEquals(BigDecimal.ZERO, accEntry.getDebit());
        assertEquals(new BigDecimal("100.00"), accEntry.getCredit());
    }

    @Test
    void testRecordSettlementTransaction_Idempotency() {
        when(branchLedgerRepository.findByBranchIdAndLedgerDate(eq(branch.getId()), any(LocalDate.class)))
                .thenReturn(Optional.of(ledger));
        
        // Simulate entry already exists
        when(ledgerEntryRepository.existsByBranchLedgerIdAndReferenceTypeAndReferenceIdAndEntryType(
                eq(ledger.getId()), eq("SETTLEMENT"), eq(transaction.getId()), eq("CREDIT")))
                .thenReturn(true);

        ledgerService.recordSettlementTransaction(transaction);

        // Verify no save calls occurred because it was skipped
        verify(ledgerEntryRepository, never()).save(any());
        verify(branchLedgerRepository, never()).save(any(BranchLedger.class));
        verify(accountingEntryRepository, never()).save(any());
    }

    @Test
    void testCloseDay_Success_AndCarryForward() {
        when(branchLedgerRepository.findByBranchIdAndLedgerDate(branch.getId(), LocalDate.now()))
                .thenReturn(Optional.of(ledger));
        ledger.setClosingBalance(new BigDecimal("500.00")); // Expected
        
        // Mock the find for tomorrow to return empty so it generates a new ledger
        when(branchLedgerRepository.findByBranchIdAndLedgerDate(branch.getId(), LocalDate.now().plusDays(1)))
                .thenReturn(Optional.empty());
        when(branchRepository.findById(branch.getId())).thenReturn(Optional.of(branch));
        when(branchLedgerRepository.findFirstByBranchIdAndLedgerDateLessThanOrderByLedgerDateDesc(
                branch.getId(), LocalDate.now().plusDays(1)))
                .thenReturn(Optional.of(ledger));
        
        when(branchCashBalanceRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(branchLedgerRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        BranchCashBalance result = ledgerService.closeDay(branch.getId(), LocalDate.now(), new BigDecimal("490.00"));

        assertEquals(CashBalanceStatus.SHORTAGE, result.getStatus());
        assertEquals(new BigDecimal("-10.00"), result.getDifference());
        assertTrue(ledger.isClosed());
        
        // Verify tomorrow's ledger was created with correct opening balance
        ArgumentCaptor<BranchLedger> ledgerCaptor = ArgumentCaptor.forClass(BranchLedger.class);
        verify(branchLedgerRepository, times(2)).save(ledgerCaptor.capture());
        
        BranchLedger tomorrowsLedger = ledgerCaptor.getAllValues().get(1); // the 2nd save call
        assertEquals(LocalDate.now().plusDays(1), tomorrowsLedger.getLedgerDate());
        assertEquals(new BigDecimal("500.00"), tomorrowsLedger.getOpeningBalance());
    }

    @Test
    void testRecordSettlementTransaction_ThrowsIfLedgerClosed() {
        ledger.setClosed(true);
        when(branchLedgerRepository.findByBranchIdAndLedgerDate(eq(branch.getId()), any(LocalDate.class)))
                .thenReturn(Optional.of(ledger));

        assertThrows(BadRequestException.class, () -> {
            ledgerService.recordSettlementTransaction(transaction);
        });
    }
}
