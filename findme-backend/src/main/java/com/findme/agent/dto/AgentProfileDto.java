package com.findme.agent.dto;

import com.findme.agent.entity.AgentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class AgentProfileDto {
    private UUID id;
    private UUID userId;
    private String fullName;
    private String email;
    private String mobile;
    private UUID branchId;
    private AgentStatus status;
    private String vehicleType;
    private String vehicleRegistrationNumber;
    private BigDecimal currentLatitude;
    private BigDecimal currentLongitude;
    private Instant lastLocationUpdate;
}
