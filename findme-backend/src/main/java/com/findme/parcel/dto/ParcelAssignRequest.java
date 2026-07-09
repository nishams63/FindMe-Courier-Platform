package com.findme.parcel.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class ParcelAssignRequest {
    @NotNull(message = "Agent ID is required")
    private UUID agentId;
    
    @NotEmpty(message = "At least one parcel must be selected")
    private List<UUID> parcelIds;
}
