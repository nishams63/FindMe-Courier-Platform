package com.findme.seller;

import com.findme.seller.entity.Seller;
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
public interface SellerRepository extends JpaRepository<Seller, UUID> {
    Optional<Seller> findByIdAndDeletedFalse(UUID id);
    @Query("SELECT s FROM Seller s WHERE s.company.id = :cid AND s.deleted = false")
    Page<Seller> findAllByCompanyId(@Param("cid") UUID companyId, Pageable p);
    @Query("SELECT s FROM Seller s WHERE s.company.id = :cid AND s.deleted = false")
    List<Seller> findAllListByCompanyId(@Param("cid") UUID companyId);
    @Query("SELECT s FROM Seller s WHERE s.company.id = :cid AND s.deleted = false " +
           "AND (LOWER(s.name) LIKE LOWER(CONCAT('%',:q,'%')) OR s.mobile LIKE CONCAT('%',:q,'%') " +
           "OR LOWER(s.email) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Seller> search(@Param("cid") UUID companyId, @Param("q") String query, Pageable p);
    long countByCompanyIdAndDeletedFalse(UUID companyId);
}
