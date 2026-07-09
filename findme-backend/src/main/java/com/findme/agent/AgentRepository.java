package com.findme.agent;

import com.findme.agent.entity.AgentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AgentRepository extends JpaRepository<AgentProfile, UUID> {
    Optional<AgentProfile> findByUserIdAndDeletedFalse(UUID userId);
    List<AgentProfile> findByUserCompanyIdAndDeletedFalse(UUID companyId);
    List<AgentProfile> findByUserBranchIdAndDeletedFalse(UUID branchId);
}
