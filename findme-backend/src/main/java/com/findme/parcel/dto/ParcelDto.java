package com.findme.parcel.dto;

import com.findme.parcel.entity.ParcelStatus;
import com.findme.parcel.entity.PaymentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ParcelDto {
    private UUID id;
    private String trackingNumber;
    private String bookingReference;
    private String idempotencyKey;

    // Sender
    @NotBlank(message = "Sender name is required")
    private String senderName;
    @NotBlank(message = "Sender phone is required")
    private String senderPhone;
    private String senderAddress;

    // Receiver
    @NotBlank(message = "Receiver name is required")
    private String receiverName;
    @NotBlank(message = "Receiver phone is required")
    private String receiverPhone;
    @NotBlank(message = "Receiver address is required")
    private String receiverAddress;
    private String receiverCity;
    private String receiverState;
    private String receiverPincode;

    // Branch routing
    @NotNull(message = "Origin branch is required")
    private UUID originBranchId;
    private String originBranchName;
    @NotNull(message = "Destination branch is required")
    private UUID destinationBranchId;
    private String destinationBranchName;
    private UUID currentBranchId;
    private String currentBranchName;

    // Seller & Agent
    private UUID sellerId;
    private String sellerName;
    private UUID deliveryAgentId;
    private String deliveryAgentName;

    // Parcel details
    private String parcelType;
    private BigDecimal weight;
    private BigDecimal volumetricWeight;
    private String dimensions;

    // Payment
    private PaymentType paymentType;
    private BigDecimal codAmount;
    private BigDecimal courierCharge;
    private BigDecimal totalAmount;

    // Status
    private ParcelStatus status;
    private Set<ParcelStatus> nextValidStatuses;
    private String qrCode;
    private String barcode;
    private String remarks;

    // Delivery proof
    private String deliveryProofUrl;
    private String signatureUrl;
    private String deliveryPhotoUrl;

    // Timestamps
    private Instant bookedAt;
    private Instant pickedUpAt;
    private Instant deliveredAt;
    private Instant expectedDeliveryAt;
    private Instant createdAt;

    // Tracking timeline (populated on detail view)
    private List<TrackingEventDto> trackingHistory;
}
