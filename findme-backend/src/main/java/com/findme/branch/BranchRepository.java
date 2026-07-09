package com.findme.branch;

import com.findme.branch.entity.Branch;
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
public interface BranchRepository extends JpaRepository<Branch, UUID> {
    Optional<Branch> findByIdAndDeletedFalse(UUID id);
    @Query("SELECT b FROM Branch b WHERE b.company.id = :cid AND b.deleted = false")
    Page<Branch> findAllByCompanyId(@Param("cid") UUID companyId, Pageable p);
    @Query("SELECT b FROM Branch b WHERE b.company.id = :cid AND b.hub.id = :hid AND b.deleted = false")
    Page<Branch> findAllByCompanyIdAndHubId(@Param("cid") UUID companyId, @Param("hid") UUID hubId, Pageable p);
    @Query("SELECT b FROM Branch b WHERE b.company.id = :cid AND b.deleted = false " +
           "AND (LOWER(b.name) LIKE LOWER(CONCAT('%',:s,'%')) OR LOWER(b.code) LIKE LOWER(CONCAT('%',:s,'%')))")
    Page<Branch> search(@Param("cid") UUID companyId, @Param("s") String search, Pageable p);
    boolean existsByCodeAndCompanyIdAndDeletedFalse(String code, UUID companyId);
    long countByCompanyIdAndDeletedFalse(UUID companyId);
    @Query("SELECT b FROM Branch b WHERE b.company.id = :cid AND b.deleted = false")
    List<Branch> findAllListByCompanyId(@Param("cid") UUID companyId);
}
