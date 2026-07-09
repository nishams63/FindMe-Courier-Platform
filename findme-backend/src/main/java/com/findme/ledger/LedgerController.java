package com.findme.ledger;

import com.findme.ledger.dto.ReconciliationDto;
import com.findme.ledger.entity.BranchCashBalance;
import com.findme.ledger.entity.BranchLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledgers")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService ledgerService;

    @GetMapping("/branches/{branchId}/daily")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER')")
    public ResponseEntity<BranchLedger> getDailyLedger(
            @PathVariable UUID branchId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ledgerService.getOrCreateDailyLedger(branchId, date));
    }

    @PostMapping("/branches/{branchId}/close-day")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER')")
    public ResponseEntity<BranchCashBalance> closeDay(
            @PathVariable UUID branchId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam BigDecimal actualCash) {
        return ResponseEntity.ok(ledgerService.closeDay(branchId, date, actualCash));
    }

    @GetMapping("/branches/{branchId}/reconcile")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER')")
    public ResponseEntity<ReconciliationDto> reconcile(
            @PathVariable UUID branchId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ledgerService.reconcile(branchId, date));
    }
}
