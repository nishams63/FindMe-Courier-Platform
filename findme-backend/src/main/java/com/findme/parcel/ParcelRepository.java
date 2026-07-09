package com.findme.parcel;

import com.findme.parcel.entity.Parcel;
import com.findme.parcel.entity.ParcelStatus;
import com.findme.parcel.entity.PaymentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ParcelRepository extends JpaRepository<Parcel, UUID> {

    Optional<Parcel> findByTrackingNumberAndDeletedFalse(String trackingNumber);

    Optional<Parcel> findByIdAndDeletedFalse(UUID id);

    Optional<Parcel> findByIdempotencyKeyAndDeletedFalse(String idempotencyKey);

    Optional<Parcel> findFirstBySenderPhoneAndDeletedFalseOrderByCreatedAtDesc(String senderPhone);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.deleted = false")
    Page<Parcel> findAllByCompanyId(@Param("cid") UUID companyId, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.status = :status AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndStatus(@Param("cid") UUID companyId,
                                           @Param("status") ParcelStatus status, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.paymentType = :pt AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndPaymentType(@Param("cid") UUID companyId,
                                                @Param("pt") PaymentType paymentType, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.originBranch.id = :bid AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndOriginBranchId(@Param("cid") UUID companyId,
                                                    @Param("bid") UUID branchId, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.destinationBranch.id = :bid AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndDestBranchId(@Param("cid") UUID companyId,
                                                  @Param("bid") UUID branchId, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.seller.id = :sid AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndSellerId(@Param("cid") UUID companyId,
                                             @Param("sid") UUID sellerId, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.deliveryAgent.id = :aid AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndAgentId(@Param("cid") UUID companyId,
                                            @Param("aid") UUID agentId, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.deliveryAgent.id = :aid AND p.status = :status AND p.deleted = false")
    Page<Parcel> findByCompanyIdAndAgentIdAndStatus(@Param("cid") UUID companyId,
                                                    @Param("aid") UUID agentId,
                                                    @Param("status") ParcelStatus status, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.deleted = false " +
           "AND (p.trackingNumber LIKE CONCAT('%',:q,'%') " +
           "OR LOWER(p.receiverName) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR p.receiverPhone LIKE CONCAT('%',:q,'%') " +
           "OR LOWER(p.senderName) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Parcel> search(@Param("cid") UUID companyId, @Param("q") String query, Pageable p);

    @Query("SELECT p FROM Parcel p WHERE p.company.id = :cid AND p.bookedAt BETWEEN :from AND :to AND p.deleted = false")
    Page<Parcel> findByDateRange(@Param("cid") UUID companyId,
                                  @Param("from") Instant from, @Param("to") Instant to, Pageable p);

    // Public tracking — search by tracking number or receiver phone
    @Query("SELECT p FROM Parcel p WHERE (p.trackingNumber = :q OR p.receiverPhone = :q) AND p.deleted = false")
    List<Parcel> findForPublicTracking(@Param("q") String query);

    // Dashboard counts
    long countByCompanyIdAndDeletedFalse(UUID companyId);

    long countByCompanyIdAndStatusAndDeletedFalse(UUID companyId, ParcelStatus status);

    @Query("SELECT COUNT(p) FROM Parcel p WHERE p.company.id = :cid AND p.bookedAt >= :since AND p.deleted = false")
    long countTodayParcels(@Param("cid") UUID companyId, @Param("since") Instant since);

    @Query("SELECT COALESCE(SUM(p.codAmount), 0) FROM Parcel p WHERE p.company.id = :cid " +
           "AND p.status = 'DELIVERED' AND p.paymentType IN ('COD','COD_TOPAY') " +
           "AND p.deliveredAt >= :since AND p.deleted = false")
    java.math.BigDecimal sumTodayCod(@Param("cid") UUID companyId, @Param("since") Instant since);

    @Query("SELECT COALESCE(SUM(p.courierCharge), 0) FROM Parcel p WHERE p.company.id = :cid " +
           "AND p.status = 'DELIVERED' AND p.paymentType IN ('TOPAY','COD_TOPAY') " +
           "AND p.deliveredAt >= :since AND p.deleted = false")
    java.math.BigDecimal sumTodayTopay(@Param("cid") UUID companyId, @Param("since") Instant since);

    @Query(value = "SELECT nextval('tracking_number_seq')", nativeQuery = true)
    long getNextTrackingSequence();
}
