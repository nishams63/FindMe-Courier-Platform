package com.findme.common.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByCompanyIdOrderByCreatedAtDesc(UUID companyId, Pageable pageable);

    Page<AuditLog> findByCompanyIdAndUserIdOrderByCreatedAtDesc(
            UUID companyId, UUID userId, Pageable pageable);

    Page<AuditLog> findByCompanyIdAndEntityTypeAndEntityIdOrderByCreatedAtDesc(
            UUID companyId, String entityType, UUID entityId, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.companyId = :companyId " +
           "AND a.createdAt BETWEEN :from AND :to ORDER BY a.createdAt DESC")
    Page<AuditLog> findByCompanyIdAndDateRange(
            @Param("companyId") UUID companyId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.companyId = :companyId " +
           "AND a.action = :action ORDER BY a.createdAt DESC")
    Page<AuditLog> findByCompanyIdAndAction(
            @Param("companyId") UUID companyId,
            @Param("action") String action,
            Pageable pageable);
}
