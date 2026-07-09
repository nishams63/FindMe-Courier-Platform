package com.findme.parcel.dto;

import com.findme.parcel.entity.ParcelStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UpdateStatusRequest {
    @NotNull(message = "Status is required")
    private ParcelStatus status;
    private String location;
    private String remarks;
    private UUID branchId;
    private UUID deliveryAgentId;
    private BigDecimal latitude;
    private BigDecimal longitude;
    // Delivery proof fields
    private String signatureUrl;
    private String deliveryPhotoUrl;
    // Scan device fields
    private String deviceType;
    private String applicationVersion;
    private String scanMethod;
    private String deliveryOtp;
}
