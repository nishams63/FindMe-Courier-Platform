package com.findme.settlement.dto;

import com.findme.settlement.entity.SettlementStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateSettlementStatusRequest {
    @NotNull(message = "Status is required")
    private SettlementStatus status;
    private String proofUrl;
    private String remarks;
}
