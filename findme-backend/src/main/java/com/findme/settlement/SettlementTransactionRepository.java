package com.findme.settlement;

import com.findme.settlement.entity.SettlementTransaction;
import com.findme.settlement.entity.SettlementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SettlementTransactionRepository extends JpaRepository<SettlementTransaction, UUID> {

    Optional<SettlementTransaction> findByIdAndCompanyIdAndDeletedFalse(UUID id, UUID companyId);

    List<SettlementTransaction> findByCompanyIdAndParcelIdAndDeletedFalseOrderByCreatedAtAsc(UUID companyId, UUID parcelId);
    
    List<SettlementTransaction> findByCompanyIdAndStatusAndDeletedFalseOrderByCreatedAtDesc(UUID companyId, SettlementStatus status);
}
