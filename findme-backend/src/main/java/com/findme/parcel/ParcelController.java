package com.findme.parcel;

import com.findme.common.ApiResponse;
import com.findme.common.PagedResponse;
import com.findme.parcel.dto.*;
import com.findme.parcel.entity.ParcelStatus;
import com.findme.parcel.entity.PaymentType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.core.env.Environment;
import java.util.Arrays;

@RestController
@RequestMapping("/v1/parcels")
@RequiredArgsConstructor
@Tag(name = "Parcel Management", description = "Parcel booking, tracking, and status management")
public class ParcelController {

    private final ParcelService parcelService;
    private final Environment env;

    @PostMapping
    @Operation(summary = "Book a new parcel")
    public ResponseEntity<ApiResponse<ParcelDto>> create(@Valid @RequestBody ParcelDto req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Parcel booked successfully", parcelService.createParcel(req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get parcel by ID with tracking history")
    public ResponseEntity<ApiResponse<ParcelDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(parcelService.getParcelById(id)));
    }

    @GetMapping("/track/{trackingNumber}")
    @Operation(summary = "Get parcel by tracking number")
    public ResponseEntity<ApiResponse<ParcelDto>> getByTracking(@PathVariable String trackingNumber) {
        return ResponseEntity.ok(ApiResponse.success(parcelService.getParcelByTrackingNumber(trackingNumber)));
    }

    @GetMapping("/senders/{phone}")
    @Operation(summary = "Get last sender details by phone")
    public ResponseEntity<ApiResponse<ParcelDto>> getSenderByPhone(@PathVariable String phone) {
        return ResponseEntity.ok(ApiResponse.success(parcelService.getSenderByPhone(phone)));
    }

    @GetMapping
    @Operation(summary = "List parcels with pagination, search, and filters")
    public ResponseEntity<ApiResponse<PagedResponse<ParcelDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) PaymentType paymentType,
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID sellerId,
            @RequestParam(required = false) UUID agentId,
            @RequestParam(required = false) String sortBy) {
        return ResponseEntity.ok(ApiResponse.success(
                parcelService.getParcels(page, size, search, status, paymentType,
                        branchId, sellerId, agentId, sortBy)));
    }

    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @Operation(summary = "Update parcel status (state machine enforced)")
    public ResponseEntity<ApiResponse<ParcelDto>> updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                parcelService.updateStatus(id, req)));
    }

    @PostMapping("/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER', 'HUB_MANAGER')")
    @Operation(summary = "Bulk assign parcels to a delivery agent")
    public ResponseEntity<ApiResponse<Void>> assignParcels(
            @Valid @RequestBody ParcelAssignRequest req) {
        parcelService.assignParcels(req);
        return ResponseEntity.ok(ApiResponse.success("Parcels assigned successfully", null));
    }

    @PostMapping("/{id}/generate-otp")
    @PreAuthorize("hasAnyRole('DELIVERY_AGENT', 'BRANCH_MANAGER', 'SUPER_ADMIN')")
    @Operation(summary = "Generate delivery OTP for a parcel")
    public ResponseEntity<ApiResponse<String>> generateDeliveryOtp(@PathVariable UUID id) {
        String otp = parcelService.generateDeliveryOtp(id);
        boolean isDev = env.acceptsProfiles(org.springframework.core.env.Profiles.of("dev", "default"));
        
        if (isDev) {
            return ResponseEntity.ok(ApiResponse.success("OTP generated and sent successfully (DEV OTP: " + otp + ")", otp));
        }
        return ResponseEntity.ok(ApiResponse.success("OTP generated and sent successfully", null));
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get dashboard statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dashboard() {
        return ResponseEntity.ok(ApiResponse.success(parcelService.getDashboardStats()));
    }
}
