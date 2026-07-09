package com.findme.hub;

import com.findme.hub.entity.Hub;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
public interface HubRepository extends JpaRepository<Hub, UUID> {
    Optional<Hub> findByIdAndDeletedFalse(UUID id);
    @Query("SELECT h FROM Hub h WHERE h.company.id = :cid AND h.deleted = false")
    Page<Hub> findAllByCompanyId(@Param("cid") UUID companyId, Pageable p);
    @Query("SELECT h FROM Hub h WHERE h.company.id = :cid AND h.deleted = false")
    List<Hub> findAllListByCompanyId(@Param("cid") UUID companyId);
    @Query("SELECT h FROM Hub h WHERE h.company.id = :cid AND h.deleted = false " +
           "AND (LOWER(h.name) LIKE LOWER(CONCAT('%',:s,'%')) OR LOWER(h.code) LIKE LOWER(CONCAT('%',:s,'%')))")
    Page<Hub> search(@Param("cid") UUID companyId, @Param("s") String search, Pageable p);
    boolean existsByCodeAndCompanyIdAndDeletedFalse(String code, UUID companyId);
    long countByCompanyIdAndDeletedFalse(UUID companyId);
}
