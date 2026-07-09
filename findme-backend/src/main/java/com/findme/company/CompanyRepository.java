package com.findme.company;

import com.findme.company.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CompanyRepository extends JpaRepository<Company, UUID> {

    Optional<Company> findByIdAndDeletedFalse(UUID id);

    Optional<Company> findByCodeAndDeletedFalse(String code);

    Optional<Company> findByDomainAndDeletedFalse(String domain);

    boolean existsByCodeAndDeletedFalse(String code);

    boolean existsByDomainAndDeletedFalse(String domain);

    @Query("SELECT c FROM Company c WHERE c.deleted = false")
    Page<Company> findAllActive(Pageable pageable);

    @Query("SELECT c FROM Company c WHERE c.deleted = false " +
           "AND (LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.code) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Company> searchActive(@Param("search") String search, Pageable pageable);
}
