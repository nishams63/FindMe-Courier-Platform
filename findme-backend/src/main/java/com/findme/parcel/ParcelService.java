package com.findme.parcel;

import com.findme.branch.BranchRepository;
import com.findme.branch.entity.Branch;
import com.findme.common.PagedResponse;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.parcel.dto.*;
import com.findme.parcel.entity.*;
import com.findme.security.SecurityUtils;
import com.findme.seller.SellerRepository;
import com.findme.seller.entity.Seller;
import com.findme.user.UserRepository;
import com.findme.user.entity.User;
import com.findme.parcel.engine.ParcelValidationEngine;
import com.findme.parcel.engine.RateCalculatorService;
import com.findme.common.QrCodeService;
import com.findme.notification.PushNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParcelService {

    private final ParcelRepository parcelRepository;
    private final ParcelTrackingRepository trackingRepository;
    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;
    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final com.findme.settlement.SettlementService settlementService;
    private final ParcelValidationEngine parcelValidationEngine;
    private final RateCalculatorService rateCalculatorService;
    private final QrCodeService qrCodeService;
    private final PushNotificationService pushNotificationService;

    @org.springframework.beans.factory.annotation.Value("${app.tracking-url-prefix:http://localhost:3000/track?query=}")
    private String trackingUrlPrefix;
    
    // Valid status transitions
    private static final Map<ParcelStatus, Set<ParcelStatus>> VALID_TRANSITIONS = Map.of(
        ParcelStatus.BOOKED, Set.of(ParcelStatus.PICKED_UP, ParcelStatus.CANCELLED),
        ParcelStatus.PICKED_UP, Set.of(ParcelStatus.IN_TRANSIT, ParcelStatus.CANCELLED),
        ParcelStatus.IN_TRANSIT, Set.of(ParcelStatus.ARRIVED_HUB, ParcelStatus.ARRIVED_BRANCH, ParcelStatus.CANCELLED),
        ParcelStatus.ARRIVED_HUB, Set.of(ParcelStatus.IN_TRANSIT, ParcelStatus.ARRIVED_BRANCH),
        ParcelStatus.ARRIVED_BRANCH, Set.of(ParcelStatus.OUT_FOR_DELIVERY, ParcelStatus.IN_TRANSIT),
        ParcelStatus.OUT_FOR_DELIVERY, Set.of(ParcelStatus.DELIVERED, ParcelStatus.RETURNED),
        ParcelStatus.DELIVERED, Set.of(),
        ParcelStatus.RETURNED, Set.of(ParcelStatus.BOOKED),
        ParcelStatus.CANCELLED, Set.of()
    );

    @Transactional
    public ParcelDto createParcel(ParcelDto req) {
        // Validate payload
        parcelValidationEngine.validateBooking(req);

        // Check idempotency
        if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
            var existing = parcelRepository.findByIdempotencyKeyAndDeletedFalse(req.getIdempotencyKey());
            if (existing.isPresent()) {
                log.info("Returning existing parcel for idempotency key {}", req.getIdempotencyKey());
                return toDto(existing.get(), true);
            }
        }

        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Company company = companyRepository.findByIdAndDeletedFalse(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", companyId));

        Branch originBranch = branchRepository.findByIdAndDeletedFalse(req.getOriginBranchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", req.getOriginBranchId()));
        Branch destBranch = branchRepository.findByIdAndDeletedFalse(req.getDestinationBranchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", req.getDestinationBranchId()));

        Seller seller = null;
        if (req.getSellerId() != null) {
            seller = sellerRepository.findByIdAndDeletedFalse(req.getSellerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Seller", "id", req.getSellerId()));
        }

        // Generate tracking number & booking reference
        long seq = parcelRepository.getNextTrackingSequence();
        String trackingNumber = "FM" + company.getCode().substring(0, Math.min(3, company.getCode().length())) + seq;
        String bookingReference = "BKG" + System.currentTimeMillis();

        // Calculate rates & volumetric weight
        BigDecimal volumetricWeight = rateCalculatorService.calculateVolumetricWeight(req.getDimensions());
        BigDecimal courierCharge = req.getCourierCharge() != null ? req.getCourierCharge() 
            : rateCalculatorService.calculateCourierCharge(req.getWeight(), volumetricWeight);
            
        BigDecimal codAmount = req.getCodAmount() != null ? req.getCodAmount() : BigDecimal.ZERO;
        BigDecimal totalAmount = codAmount.add(courierCharge);
        
        Instant expectedDeliveryAt = rateCalculatorService.estimateDeliveryDate(originBranch.getId(), destBranch.getId(), Instant.now());

        // Generate QRs
        String qrData = trackingUrlPrefix + trackingNumber;
        String qrCodeBase64 = qrCodeService.generateQrCodeBase64(qrData, 300, 300);
        String barcodeBase64 = qrCodeService.generateBarcodeBase64(trackingNumber, 400, 100);

        Parcel parcel = Parcel.builder()
                .company(company)
                .trackingNumber(trackingNumber)
                .bookingReference(bookingReference)
                .idempotencyKey(req.getIdempotencyKey())
                .seller(seller)
                .senderName(req.getSenderName())
                .senderPhone(req.getSenderPhone())
                .senderAddress(req.getSenderAddress())
                .receiverName(req.getReceiverName())
                .receiverPhone(req.getReceiverPhone())
                .receiverAddress(req.getReceiverAddress())
                .receiverCity(req.getReceiverCity())
                .receiverState(req.getReceiverState())
                .receiverPincode(req.getReceiverPincode())
                .originBranch(originBranch)
                .destinationBranch(destBranch)
                .currentBranch(originBranch)
                .parcelType(req.getParcelType() != null ? req.getParcelType() : "DOCUMENT")
                .weight(req.getWeight())
                .volumetricWeight(volumetricWeight)
                .dimensions(req.getDimensions())
                .paymentType(req.getPaymentType() != null ? req.getPaymentType() : PaymentType.PREPAID)
                .codAmount(codAmount)
                .courierCharge(courierCharge)
                .totalAmount(totalAmount)
                .status(ParcelStatus.BOOKED)
                .remarks(req.getRemarks())
                .qrCode(qrCodeBase64)
                .barcode(barcodeBase64)
                .expectedDeliveryAt(expectedDeliveryAt)
                .build();

        parcel = parcelRepository.save(parcel);

        // Create initial tracking event
        createTrackingEvent(parcel, ParcelStatus.BOOKED,
                originBranch.getName() + ", " + originBranch.getCity(), "Parcel booked",
                "SYSTEM", "1.0", "SYSTEM");

        auditLogService.log("CREATE_PARCEL", "Parcel", parcel.getId(), null, req);
        log.info("Created parcel {} with tracking number {}", parcel.getId(), trackingNumber);

        return toDto(parcel, true);
    }

    @Transactional
    public void assignParcels(ParcelAssignRequest req) {
        User agent = userRepository.findByIdAndDeletedFalse(req.getAgentId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", req.getAgentId()));

        List<Parcel> parcels = parcelRepository.findAllById(req.getParcelIds());
        if (parcels.isEmpty()) {
            throw new BadRequestException("No valid parcels provided");
        }

        for (Parcel parcel : parcels) {
            if (parcel.getStatus() != ParcelStatus.ARRIVED_BRANCH) {
                log.warn("Parcel {} cannot be assigned because it is not in ARRIVED_BRANCH status", parcel.getTrackingNumber());
                continue;
            }
            
            ParcelStatus oldStatus = parcel.getStatus();
            parcel.setDeliveryAgent(agent);
            parcel.setStatus(ParcelStatus.OUT_FOR_DELIVERY);
            parcelRepository.save(parcel);

            createTrackingEvent(parcel, ParcelStatus.OUT_FOR_DELIVERY, 
                parcel.getCurrentBranch() != null ? parcel.getCurrentBranch().getName() : null, 
                "Assigned to delivery agent " + agent.getFullName(), 
                "SYSTEM", null, null);

            auditLogService.log("ASSIGN_PARCEL", "Parcel", parcel.getId(), 
                Map.of("oldStatus", oldStatus), Map.of("newStatus", ParcelStatus.OUT_FOR_DELIVERY, "agentId", agent.getId()));
        }

        // Send Push Notification
        if (agent.getFcmToken() != null && !agent.getFcmToken().isBlank()) {
            pushNotificationService.sendPushNotification(
                agent.getFcmToken(),
                "New Parcels Assigned",
                "You have been assigned " + parcels.size() + " parcels for delivery today."
            );
        }
    }

    @Transactional
    public String generateDeliveryOtp(UUID parcelId) {
        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(parcelId)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel", "id", parcelId));

        if (parcel.getStatus() != ParcelStatus.OUT_FOR_DELIVERY) {
            throw new BadRequestException("OTP can only be generated when parcel is OUT_FOR_DELIVERY");
        }

        // Generate 6-digit OTP
        String otp = String.format("%06d", new java.util.Random().nextInt(1000000));
        parcel.setDeliveryOtp(otp);
        parcelRepository.save(parcel);

        log.info("MOCK SMS: OTP for delivery of parcel {} is {}. Sent to receiver phone {}", 
            parcel.getTrackingNumber(), otp, parcel.getReceiverPhone());
        return otp;
    }

    @Transactional
    public ParcelDto updateStatus(UUID parcelId, UpdateStatusRequest req) {
        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(parcelId)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel", "id", parcelId));

        ParcelStatus currentStatus = parcel.getStatus();
        ParcelStatus newStatus = req.getStatus();

        // Prevent duplicate tracking events if status unchanged
        if (currentStatus == newStatus) {
            return toDto(parcel, true);
        }

        // Validate status transition
        Set<ParcelStatus> validNext = VALID_TRANSITIONS.get(currentStatus);
        if (validNext == null || !validNext.contains(newStatus)) {
            throw new BadRequestException(
                    String.format("Invalid status transition: %s → %s", currentStatus, newStatus));
        }

        ParcelStatus oldStatus = parcel.getStatus();
        parcel.setStatus(newStatus);

        // Update branch tracking
        if (req.getBranchId() != null) {
            Branch branch = branchRepository.findByIdAndDeletedFalse(req.getBranchId())
                    .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", req.getBranchId()));
            parcel.setCurrentBranch(branch);
        }

        // Assign delivery agent
        if (req.getDeliveryAgentId() != null) {
            User agent = userRepository.findByIdAndDeletedFalse(req.getDeliveryAgentId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", req.getDeliveryAgentId()));
            parcel.setDeliveryAgent(agent);
        }

        // Handle specific status events
        switch (newStatus) {
            case PICKED_UP -> parcel.setPickedUpAt(Instant.now());
            case DELIVERED -> {
                // Verify OTP
                if (parcel.getDeliveryOtp() != null) {
                    if (req.getDeliveryOtp() == null || !parcel.getDeliveryOtp().equals(req.getDeliveryOtp())) {
                        throw new BadRequestException("Invalid or missing Delivery OTP");
                    }
                } else {
                    log.warn("Parcel {} is being delivered without OTP verification because none was generated", parcel.getTrackingNumber());
                }

                parcel.setDeliveredAt(Instant.now());
                if (req.getSignatureUrl() != null) parcel.setSignatureUrl(req.getSignatureUrl());
                if (req.getDeliveryPhotoUrl() != null) parcel.setDeliveryPhotoUrl(req.getDeliveryPhotoUrl());
                if (req.getLatitude() != null) parcel.setDeliveryLatitude(req.getLatitude());
                if (req.getLongitude() != null) parcel.setDeliveryLongitude(req.getLongitude());
            }
            default -> {}
        }

        parcel = parcelRepository.save(parcel);

        // Create tracking event
        String location = req.getLocation();
        if (location == null && parcel.getCurrentBranch() != null) {
            location = parcel.getCurrentBranch().getName();
        }
        createTrackingEvent(parcel, newStatus, location, req.getRemarks(),
                req.getDeviceType(), req.getApplicationVersion(), req.getScanMethod());

        auditLogService.log("UPDATE_PARCEL_STATUS", "Parcel", parcel.getId(),
                Map.of("oldStatus", oldStatus), Map.of("newStatus", newStatus));

        if (newStatus == ParcelStatus.DELIVERED) {
            settlementService.handleParcelDelivery(parcel);
        }

        return toDto(parcel, true);
    }

    @Transactional(readOnly = true)
    public ParcelDto getParcelById(UUID id) {
        Parcel parcel = parcelRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel", "id", id));
        return toDto(parcel, true);
    }

    @Transactional(readOnly = true)
    public ParcelDto getParcelByTrackingNumber(String trackingNumber) {
        Parcel parcel = parcelRepository.findByTrackingNumberAndDeletedFalse(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Parcel", "trackingNumber", trackingNumber));
        return toDto(parcel, true);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ParcelDto> getParcels(int page, int size, String search,
                                                ParcelStatus status, PaymentType paymentType,
                                                UUID branchId, UUID sellerId, UUID agentId,
                                                String sortBy) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        if (SecurityUtils.hasRole("DELIVERY_AGENT")) {
            agentId = SecurityUtils.getCurrentUserId();
        }

        Sort sort = Sort.by(Sort.Direction.DESC, sortBy != null ? sortBy : "bookedAt");
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Parcel> parcels;
        if (search != null && !search.isBlank()) {
            parcels = parcelRepository.search(companyId, search.trim(), pageable);
        } else if (agentId != null && status != null) {
            parcels = parcelRepository.findByCompanyIdAndAgentIdAndStatus(companyId, agentId, status, pageable);
        } else if (status != null) {
            parcels = parcelRepository.findByCompanyIdAndStatus(companyId, status, pageable);
        } else if (paymentType != null) {
            parcels = parcelRepository.findByCompanyIdAndPaymentType(companyId, paymentType, pageable);
        } else if (sellerId != null) {
            parcels = parcelRepository.findByCompanyIdAndSellerId(companyId, sellerId, pageable);
        } else if (agentId != null) {
            parcels = parcelRepository.findByCompanyIdAndAgentId(companyId, agentId, pageable);
        } else if (branchId != null) {
            parcels = parcelRepository.findByCompanyIdAndOriginBranchId(companyId, branchId, pageable);
        } else {
            parcels = parcelRepository.findAllByCompanyId(companyId, pageable);
        }

        return PagedResponse.of(
                parcels.getContent().stream().map(p -> toDto(p, false)).toList(),
                parcels.getNumber(), parcels.getSize(),
                parcels.getTotalElements(), parcels.getTotalPages()
        );
    }

    /** Public tracking endpoint — no auth required */
    @Transactional(readOnly = true)
    public List<ParcelDto> publicTrack(String query) {
        List<Parcel> parcels = parcelRepository.findForPublicTracking(query.trim());
        return parcels.stream().map(p -> toDto(p, true)).toList();
    }

    @Transactional(readOnly = true)
    public ParcelDto getSenderByPhone(String phone) {
        return parcelRepository.findFirstBySenderPhoneAndDeletedFalseOrderByCreatedAtDesc(phone)
                .map(p -> toDto(p, false))
                .orElseThrow(() -> new ResourceNotFoundException("Sender", "phone", phone));
    }

    /** Dashboard statistics */
    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStats() {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Instant todayStart = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC);

        return Map.of(
            "totalParcels", parcelRepository.countByCompanyIdAndDeletedFalse(companyId),
            "todayParcels", parcelRepository.countTodayParcels(companyId, todayStart),
            "todayCod", parcelRepository.sumTodayCod(companyId, todayStart),
            "todayTopay", parcelRepository.sumTodayTopay(companyId, todayStart),
            "inTransit", parcelRepository.countByCompanyIdAndStatusAndDeletedFalse(companyId, ParcelStatus.IN_TRANSIT),
            "outForDelivery", parcelRepository.countByCompanyIdAndStatusAndDeletedFalse(companyId, ParcelStatus.OUT_FOR_DELIVERY),
            "delivered", parcelRepository.countByCompanyIdAndStatusAndDeletedFalse(companyId, ParcelStatus.DELIVERED),
            "returned", parcelRepository.countByCompanyIdAndStatusAndDeletedFalse(companyId, ParcelStatus.RETURNED)
        );
    }

    private void createTrackingEvent(Parcel parcel, ParcelStatus status,
                                      String location, String remarks,
                                      String deviceType, String applicationVersion, String scanMethod) {
        ParcelTracking tracking = ParcelTracking.builder()
                .parcel(parcel)
                .status(status)
                .location(location)
                .remarks(remarks)
                .deviceType(deviceType)
                .applicationVersion(applicationVersion)
                .scanMethod(scanMethod)
                .updatedBy(SecurityUtils.getCurrentUserId())
                .build();
        trackingRepository.save(tracking);
    }

    private ParcelDto toDto(Parcel p, boolean includeTracking) {
        ParcelDto dto = ParcelDto.builder()
                .id(p.getId())
                .trackingNumber(p.getTrackingNumber())
                .bookingReference(p.getBookingReference())
                .idempotencyKey(p.getIdempotencyKey())
                .senderName(p.getSenderName()).senderPhone(p.getSenderPhone()).senderAddress(p.getSenderAddress())
                .receiverName(p.getReceiverName()).receiverPhone(p.getReceiverPhone())
                .receiverAddress(p.getReceiverAddress()).receiverCity(p.getReceiverCity())
                .receiverState(p.getReceiverState()).receiverPincode(p.getReceiverPincode())
                .originBranchId(p.getOriginBranch().getId())
                .originBranchName(p.getOriginBranch().getName())
                .destinationBranchId(p.getDestinationBranch().getId())
                .destinationBranchName(p.getDestinationBranch().getName())
                .currentBranchId(p.getCurrentBranch() != null ? p.getCurrentBranch().getId() : null)
                .currentBranchName(p.getCurrentBranch() != null ? p.getCurrentBranch().getName() : null)
                .sellerId(p.getSeller() != null ? p.getSeller().getId() : null)
                .sellerName(p.getSeller() != null ? p.getSeller().getName() : null)
                .deliveryAgentId(p.getDeliveryAgent() != null ? p.getDeliveryAgent().getId() : null)
                .deliveryAgentName(p.getDeliveryAgent() != null ? p.getDeliveryAgent().getFullName() : null)
                .parcelType(p.getParcelType()).weight(p.getWeight()).volumetricWeight(p.getVolumetricWeight()).dimensions(p.getDimensions())
                .paymentType(p.getPaymentType()).codAmount(p.getCodAmount())
                .courierCharge(p.getCourierCharge()).totalAmount(p.getTotalAmount())
                .status(p.getStatus()).qrCode(p.getQrCode()).barcode(p.getBarcode())
                .remarks(p.getRemarks())
                .deliveryProofUrl(p.getDeliveryProofUrl()).signatureUrl(p.getSignatureUrl())
                .deliveryPhotoUrl(p.getDeliveryPhotoUrl())
                .bookedAt(p.getBookedAt()).pickedUpAt(p.getPickedUpAt())
                .deliveredAt(p.getDeliveredAt()).expectedDeliveryAt(p.getExpectedDeliveryAt())
                .createdAt(p.getCreatedAt())
                .nextValidStatuses(VALID_TRANSITIONS.getOrDefault(p.getStatus(), java.util.Collections.emptySet()))
                .build();

        if (includeTracking) {
            List<ParcelTracking> events = trackingRepository.findByParcelIdOrderByCreatedAtAsc(p.getId());
            dto.setTrackingHistory(events.stream().map(e -> TrackingEventDto.builder()
                    .id(e.getId())
                    .status(e.getStatus())
                    .statusLabel(formatStatus(e.getStatus()))
                    .location(e.getLocation())
                    .remarks(e.getRemarks())
                    .latitude(e.getLatitude())
                    .longitude(e.getLongitude())
                    .timestamp(e.getCreatedAt())
                    .build()).toList());
        }
        return dto;
    }

    private String formatStatus(ParcelStatus status) {
        return switch (status) {
            case BOOKED -> "Parcel Booked";
            case PICKED_UP -> "Picked Up";
            case IN_TRANSIT -> "In Transit";
            case ARRIVED_HUB -> "Arrived at Hub";
            case ARRIVED_BRANCH -> "Arrived at Branch";
            case OUT_FOR_DELIVERY -> "Out for Delivery";
            case DELIVERED -> "Delivered";
            case RETURNED -> "Returned";
            case CANCELLED -> "Cancelled";
        };
    }
}
