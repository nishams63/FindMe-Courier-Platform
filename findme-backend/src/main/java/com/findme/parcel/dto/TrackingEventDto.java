package com.findme.parcel.dto;

import com.findme.parcel.entity.ParcelStatus;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TrackingEventDto {
    private UUID id;
    private ParcelStatus status;
    private String statusLabel;
    private String location;
    private String remarks;
    private String updatedByName;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Instant timestamp;
}
