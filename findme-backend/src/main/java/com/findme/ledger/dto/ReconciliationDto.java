package com.findme.ledger.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class ReconciliationDto {
    private String status; // MATCHED, MISMATCH
    private BigDecimal settlementTotal;
    private BigDecimal ledgerTotal;
    private BigDecimal difference;
    private String message;
}
