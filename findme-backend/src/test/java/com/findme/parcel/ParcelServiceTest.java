package com.findme.parcel;

import com.findme.branch.BranchRepository;
import com.findme.branch.entity.Branch;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.parcel.dto.ParcelDto;
import com.findme.parcel.dto.UpdateStatusRequest;
import com.findme.parcel.entity.Parcel;
import com.findme.parcel.entity.ParcelStatus;
import com.findme.parcel.entity.ParcelTracking;
import com.findme.parcel.entity.PaymentType;
import com.findme.parcel.engine.ParcelValidationEngine;
import com.findme.parcel.engine.RateCalculatorService;
import com.findme.common.QrCodeService;
import com.findme.security.SecurityUtils;
import com.findme.seller.SellerRepository;
import com.findme.user.UserRepository;
import com.findme.settlement.SettlementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParcelServiceTest {

    @Mock private ParcelRepository parcelRepository;
    @Mock private ParcelTrackingRepository trackingRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private BranchRepository branchRepository;
    @Mock private SellerRepository sellerRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private SettlementService settlementService;

    @Spy private ParcelValidationEngine parcelValidationEngine;
    @Spy private RateCalculatorService rateCalculatorService;
    @Spy private QrCodeService qrCodeService;

    @InjectMocks
    private ParcelService parcelService;

    private UUID parcelId;
    private Parcel parcel;
    private Branch originBranch;
    private Company company;

    @BeforeEach
    void setUp() {
        parcelId = UUID.randomUUID();
        Company company = new Company();
        company.setId(UUID.randomUUID());
        company.setCode("FINDME");
        this.company = company;

        originBranch = new Branch();
        originBranch.setId(UUID.randomUUID());
        originBranch.setName("Origin Branch");

        parcel = Parcel.builder()
                .company(company)
                .trackingNumber("FMTEST123")
                .originBranch(originBranch)
                .destinationBranch(originBranch)
                .currentBranch(originBranch)
                .status(ParcelStatus.BOOKED)
                .build();
        parcel.setId(parcelId);
    }

    @Test
    void testCreateParcel_Success() {
        try (MockedStatic<SecurityUtils> utilities = mockStatic(SecurityUtils.class)) {
            UUID userId = UUID.randomUUID();
            utilities.when(SecurityUtils::getCurrentCompanyId).thenReturn(company.getId());
            utilities.when(SecurityUtils::getCurrentUserId).thenReturn(userId);

            ParcelDto req = new ParcelDto();
            req.setOriginBranchId(originBranch.getId());
            req.setDestinationBranchId(originBranch.getId());
            req.setWeight(new BigDecimal("10.0"));
            req.setPaymentType(PaymentType.PREPAID);
            req.setIdempotencyKey("idemp-key-123");

            when(parcelRepository.findByIdempotencyKeyAndDeletedFalse("idemp-key-123")).thenReturn(Optional.empty());
            when(companyRepository.findByIdAndDeletedFalse(company.getId())).thenReturn(Optional.of(company));
            when(branchRepository.findByIdAndDeletedFalse(originBranch.getId())).thenReturn(Optional.of(originBranch));
            when(parcelRepository.getNextTrackingSequence()).thenReturn(100L);
            when(parcelRepository.save(any(Parcel.class))).thenAnswer(i -> {
                Parcel p = i.getArgument(0);
                p.setId(UUID.randomUUID());
                p.setCreatedAt(Instant.now());
                return p;
            });

            ParcelDto result = parcelService.createParcel(req);

            assertNotNull(result);
            assertEquals("FMFIN100", result.getTrackingNumber()); // FINDME -> FIN
            assertNotNull(result.getBookingReference());
            assertNotNull(result.getQrCode());
            assertNotNull(result.getBarcode());
            assertEquals(new BigDecimal("500.00"), result.getCourierCharge()); // 10kg * 50

            verify(parcelRepository, times(1)).save(any(Parcel.class));
            verify(trackingRepository, times(1)).save(any());
            verify(auditLogService, times(1)).log(eq("CREATE_PARCEL"), eq("Parcel"), any(), any(), any());
        }
    }

    @Test
    void testCreateParcel_Idempotency() {
        try (MockedStatic<SecurityUtils> utilities = mockStatic(SecurityUtils.class)) {
            utilities.when(SecurityUtils::getCurrentCompanyId).thenReturn(company.getId());

            ParcelDto req = new ParcelDto();
            req.setIdempotencyKey("idemp-key-123");
            req.setWeight(new BigDecimal("2.0"));

            Parcel existingParcel = new Parcel();
            existingParcel.setId(UUID.randomUUID());
            existingParcel.setTrackingNumber("FMFIN999");
            existingParcel.setOriginBranch(originBranch);
            existingParcel.setDestinationBranch(originBranch);

            when(parcelRepository.findByIdempotencyKeyAndDeletedFalse("idemp-key-123"))
                .thenReturn(Optional.of(existingParcel));

            ParcelDto result = parcelService.createParcel(req);

            assertEquals("FMFIN999", result.getTrackingNumber());
            verify(parcelRepository, never()).save(any());
        }
    }

    @Test
    void testUpdateStatus_Success_CreatesTrackingAndAuditLog() {
        // Arrange
        UpdateStatusRequest req = new UpdateStatusRequest();
        req.setStatus(ParcelStatus.PICKED_UP);
        req.setLocation("Warehouse A");
        req.setRemarks("Picked up securely");
        req.setDeviceType("Scanner Device");
        req.setApplicationVersion("1.0.0");
        req.setScanMethod("CAMERA");

        when(parcelRepository.findByIdAndDeletedFalse(parcelId)).thenReturn(Optional.of(parcel));
        when(parcelRepository.save(any(Parcel.class))).thenReturn(parcel);

        ParcelTracking savedTracking = ParcelTracking.builder()
                .id(UUID.randomUUID())
                .status(ParcelStatus.PICKED_UP)
                .location("Warehouse A")
                .build();
        when(trackingRepository.findByParcelIdOrderByCreatedAtAsc(parcelId)).thenReturn(List.of(savedTracking));

        // Act
        ParcelDto result = parcelService.updateStatus(parcelId, req);

        // Assert
        assertEquals(ParcelStatus.PICKED_UP, parcel.getStatus());
        assertNotNull(parcel.getPickedUpAt());

        verify(trackingRepository, times(1)).save(argThat(tracking -> 
            tracking.getParcel().getId().equals(parcelId) &&
            tracking.getStatus() == ParcelStatus.PICKED_UP &&
            "Warehouse A".equals(tracking.getLocation()) &&
            "Picked up securely".equals(tracking.getRemarks()) &&
            "Scanner Device".equals(tracking.getDeviceType()) &&
            "1.0.0".equals(tracking.getApplicationVersion()) &&
            "CAMERA".equals(tracking.getScanMethod())
        ));

        verify(auditLogService, times(1)).log(
                eq("UPDATE_PARCEL_STATUS"),
                eq("Parcel"),
                eq(parcelId),
                any(),
                any()
        );

        assertEquals(ParcelStatus.PICKED_UP, result.getStatus());
        assertEquals(1, result.getTrackingHistory().size());
        assertEquals(ParcelStatus.PICKED_UP, result.getTrackingHistory().get(0).getStatus());
    }

    @Test
    void testUpdateStatus_SameStatus_ReturnsCurrentParcel() {
        // Arrange
        UpdateStatusRequest req = new UpdateStatusRequest();
        req.setStatus(ParcelStatus.BOOKED); // same as current

        when(parcelRepository.findByIdAndDeletedFalse(parcelId)).thenReturn(Optional.of(parcel));
        when(trackingRepository.findByParcelIdOrderByCreatedAtAsc(parcelId)).thenReturn(List.of());

        // Act
        ParcelDto result = parcelService.updateStatus(parcelId, req);

        // Assert
        assertEquals(ParcelStatus.BOOKED, result.getStatus());
        verify(trackingRepository, never()).save(any());
        verify(parcelRepository, never()).save(any());
    }

    @Test
    void testUpdateStatus_InvalidTransition_ThrowsException() {
        // Arrange
        UpdateStatusRequest req = new UpdateStatusRequest();
        req.setStatus(ParcelStatus.DELIVERED); // Cannot go from BOOKED directly to DELIVERED

        when(parcelRepository.findByIdAndDeletedFalse(parcelId)).thenReturn(Optional.of(parcel));

        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            parcelService.updateStatus(parcelId, req);
        });

        assertTrue(exception.getMessage().contains("Invalid status transition"));
        verify(parcelRepository, never()).save(any());
        verify(trackingRepository, never()).save(any());
    }

    @Test
    void testGetParcelById_IncludesTrackingHistory() {
        // Arrange
        when(parcelRepository.findByIdAndDeletedFalse(parcelId)).thenReturn(Optional.of(parcel));
        
        ParcelTracking tracking1 = ParcelTracking.builder().id(UUID.randomUUID()).status(ParcelStatus.BOOKED).createdAt(Instant.now().minusSeconds(3600)).build();
        ParcelTracking tracking2 = ParcelTracking.builder().id(UUID.randomUUID()).status(ParcelStatus.PICKED_UP).createdAt(Instant.now()).build();
        
        when(trackingRepository.findByParcelIdOrderByCreatedAtAsc(parcelId)).thenReturn(List.of(tracking1, tracking2));

        // Act
        ParcelDto result = parcelService.getParcelById(parcelId);

        // Assert
        assertNotNull(result.getTrackingHistory());
        assertEquals(2, result.getTrackingHistory().size());
        assertEquals(ParcelStatus.BOOKED, result.getTrackingHistory().get(0).getStatus());
        assertEquals(ParcelStatus.PICKED_UP, result.getTrackingHistory().get(1).getStatus());
    }

    @Test
    void testAssignParcels_Success() {
        UUID agentId = UUID.randomUUID();
        com.findme.user.entity.User agent = new com.findme.user.entity.User();
        agent.setId(agentId);
        agent.setFullName("Agent Bob");
        agent.setEmail("agent@findme.com");

        parcel.setStatus(ParcelStatus.ARRIVED_BRANCH);

        com.findme.parcel.dto.ParcelAssignRequest req = new com.findme.parcel.dto.ParcelAssignRequest();
        req.setAgentId(agentId);
        req.setParcelIds(List.of(parcelId));

        when(userRepository.findByIdAndDeletedFalse(agentId)).thenReturn(Optional.of(agent));
        when(parcelRepository.findAllById(List.of(parcelId))).thenReturn(List.of(parcel));
        when(parcelRepository.save(any(Parcel.class))).thenReturn(parcel);

        parcelService.assignParcels(req);

        assertEquals(ParcelStatus.OUT_FOR_DELIVERY, parcel.getStatus());
        assertEquals(agent, parcel.getDeliveryAgent());
        verify(parcelRepository, times(1)).save(parcel);
        verify(trackingRepository, times(1)).save(any());
        verify(auditLogService, times(1)).log(eq("ASSIGN_PARCEL"), eq("Parcel"), eq(parcelId), any(), any());
    }

    @Test
    void testUpdateStatus_Delivered_Success() {
        UUID agentId = UUID.randomUUID();
        com.findme.user.entity.User agent = new com.findme.user.entity.User();
        agent.setId(agentId);
        parcel.setDeliveryAgent(agent);
        parcel.setStatus(ParcelStatus.OUT_FOR_DELIVERY);
        parcel.setDeliveryOtp("123456");
        parcel.setCodAmount(new BigDecimal("1000.00"));

        UpdateStatusRequest req = new UpdateStatusRequest();
        req.setStatus(ParcelStatus.DELIVERED);
        req.setDeliveryOtp("123456");
        req.setSignatureUrl("sig-url");
        req.setDeliveryPhotoUrl("photo-url");

        when(parcelRepository.findByIdAndDeletedFalse(parcelId)).thenReturn(Optional.of(parcel));
        when(parcelRepository.save(any(Parcel.class))).thenReturn(parcel);
        when(trackingRepository.findByParcelIdOrderByCreatedAtAsc(parcelId)).thenReturn(List.of());

        ParcelDto result = parcelService.updateStatus(parcelId, req);

        assertEquals(ParcelStatus.DELIVERED, parcel.getStatus());
        assertEquals("sig-url", parcel.getSignatureUrl());
        assertEquals("photo-url", parcel.getDeliveryPhotoUrl());
        assertNotNull(parcel.getDeliveredAt());

        verify(settlementService, times(1)).handleParcelDelivery(parcel);
        verify(parcelRepository, times(1)).save(parcel);
    }
}
