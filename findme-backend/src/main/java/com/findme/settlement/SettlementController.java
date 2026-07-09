package com.findme.settlement;

import com.findme.settlement.dto.SettlementTransactionDto;
import com.findme.settlement.dto.UpdateSettlementStatusRequest;
import com.findme.settlement.entity.SettlementStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/settlements")
@RequiredArgsConstructor
public class SettlementController {

    private final SettlementService settlementService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER', 'DELIVERY_AGENT')")
    public ResponseEntity<List<SettlementTransactionDto>> getSettlements(
            @RequestParam(required = false) UUID parcelId,
            @RequestParam(required = false) SettlementStatus status) {
        
        if (parcelId != null) {
            return ResponseEntity.ok(settlementService.getTransactionsByParcel(parcelId));
        } else if (status != null) {
            return ResponseEntity.ok(settlementService.getTransactionsByStatus(status));
        }
        return ResponseEntity.badRequest().build();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER', 'DELIVERY_AGENT')")
    public ResponseEntity<SettlementTransactionDto> getSettlement(@PathVariable UUID id) {
        return ResponseEntity.ok(settlementService.getTransactionById(id));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER')")
    public ResponseEntity<SettlementTransactionDto> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSettlementStatusRequest request) {
        return ResponseEntity.ok(settlementService.updateStatus(id, request));
    }
}
