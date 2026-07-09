package com.findme.branch;

import com.findme.branch.dto.BranchDto;
import com.findme.branch.entity.Branch;
import com.findme.common.PagedResponse;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.hub.HubRepository;
import com.findme.hub.entity.Hub;
import com.findme.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Slf4j @Service @RequiredArgsConstructor
public class BranchService {
    private final BranchRepository branchRepository;
    private final CompanyRepository companyRepository;
    private final HubRepository hubRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public BranchDto createBranch(BranchDto req) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        if (branchRepository.existsByCodeAndCompanyIdAndDeletedFalse(req.getCode(), companyId))
            throw new BadRequestException("Branch code already exists: " + req.getCode());
        Company company = companyRepository.findByIdAndDeletedFalse(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", companyId));
        Hub hub = null;
        if (req.getHubId() != null) {
            hub = hubRepository.findByIdAndDeletedFalse(req.getHubId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hub", "id", req.getHubId()));
        }
        Branch branch = Branch.builder()
                .company(company).hub(hub).name(req.getName()).code(req.getCode().toUpperCase())
                .address(req.getAddress()).city(req.getCity()).state(req.getState())
                .contact(req.getContact()).managerId(req.getManagerId()).build();
        branch = branchRepository.save(branch);
        auditLogService.log("CREATE_BRANCH", "Branch", branch.getId(), null, req);
        return toDto(branch);
    }

    @Transactional(readOnly = true)
    public BranchDto getBranchById(UUID id) {
        Branch b = branchRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", id));
        return toDto(b);
    }

    @Transactional(readOnly = true)
    public PagedResponse<BranchDto> getBranches(int page, int size, String search, UUID hubId) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"));
        Page<Branch> branches;
        if (search != null && !search.isBlank())
            branches = branchRepository.search(companyId, search.trim(), pageable);
        else if (hubId != null)
            branches = branchRepository.findAllByCompanyIdAndHubId(companyId, hubId, pageable);
        else
            branches = branchRepository.findAllByCompanyId(companyId, pageable);
        return PagedResponse.of(branches.getContent().stream().map(this::toDto).toList(),
                branches.getNumber(), branches.getSize(), branches.getTotalElements(), branches.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<BranchDto> getAllBranchesList() {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        return branchRepository.findAllListByCompanyId(companyId).stream().map(this::toDto).toList();
    }

    @Transactional
    public BranchDto updateBranch(UUID id, BranchDto req) {
        Branch branch = branchRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", id));
        if (req.getName() != null) branch.setName(req.getName());
        if (req.getAddress() != null) branch.setAddress(req.getAddress());
        if (req.getCity() != null) branch.setCity(req.getCity());
        if (req.getState() != null) branch.setState(req.getState());
        if (req.getContact() != null) branch.setContact(req.getContact());
        if (req.getManagerId() != null) branch.setManagerId(req.getManagerId());
        if (req.getHubId() != null) {
            Hub hub = hubRepository.findByIdAndDeletedFalse(req.getHubId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hub", "id", req.getHubId()));
            branch.setHub(hub);
        }
        branch = branchRepository.save(branch);
        auditLogService.log("UPDATE_BRANCH", "Branch", branch.getId());
        return toDto(branch);
    }

    @Transactional
    public void deleteBranch(UUID id) {
        Branch branch = branchRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch", "id", id));
        branch.setDeleted(true);
        branch.setActive(false);
        branchRepository.save(branch);
        auditLogService.log("DELETE_BRANCH", "Branch", id);
    }

    private BranchDto toDto(Branch b) {
        return BranchDto.builder()
                .id(b.getId()).name(b.getName()).code(b.getCode())
                .hubId(b.getHub() != null ? b.getHub().getId() : null)
                .hubName(b.getHub() != null ? b.getHub().getName() : null)
                .address(b.getAddress()).city(b.getCity()).state(b.getState())
                .contact(b.getContact()).managerId(b.getManagerId())
                .active(b.isActive()).createdAt(b.getCreatedAt()).build();
    }
}
