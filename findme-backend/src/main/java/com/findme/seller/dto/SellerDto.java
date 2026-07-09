package com.findme.seller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SellerDto {
    private UUID id;
    @NotBlank(message = "Seller name is required") @Size(max = 200)
    private String name;
    private String mobile;
    private String email;
    private String gstNumber;
    private String bankAccount;
    private String ifscCode;
    private String upiId;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private boolean active;
    private Instant createdAt;
    // Dashboard stats
    private Long totalOrders;
    private BigDecimal totalCod;
    private BigDecimal pendingSettlement;
    private BigDecimal settledAmount;
}
