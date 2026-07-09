package com.findme.hub;

import com.findme.common.PagedResponse;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.hub.dto.HubDto;
import com.findme.hub.entity.Hub;
import com.findme.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class HubService {
    private final HubRepository hubRepository;
    private final CompanyRepository companyRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public HubDto createHub(HubDto req) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        if (hubRepository.existsByCodeAndCompanyIdAndDeletedFalse(req.getCode(), companyId))
            throw new BadRequestException("Hub code already exists: " + req.getCode());
        Company company = companyRepository.findByIdAndDeletedFalse(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", companyId));
        Hub hub = Hub.builder().company(company).name(req.getName()).code(req.getCode().toUpperCase())
                .address(req.getAddress()).city(req.getCity()).state(req.getState())
                .contact(req.getContact()).build();
        hub = hubRepository.save(hub);
        auditLogService.log("CREATE_HUB", "Hub", hub.getId(), null, req);
        return toDto(hub);
    }

    @Transactional(readOnly = true)
    public HubDto getHubById(UUID id) {
        Hub h = hubRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hub", "id", id));
        return toDto(h);
    }

    @Transactional(readOnly = true)
    public PagedResponse<HubDto> getHubs(int page, int size, String search) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"));
        Page<Hub> hubs = (search != null && !search.isBlank())
                ? hubRepository.search(companyId, search.trim(), pageable)
                : hubRepository.findAllByCompanyId(companyId, pageable);
        return PagedResponse.of(hubs.getContent().stream().map(this::toDto).toList(),
                hubs.getNumber(), hubs.getSize(), hubs.getTotalElements(), hubs.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<HubDto> getAllHubsList() {
        return hubRepository.findAllListByCompanyId(SecurityUtils.getCurrentCompanyId())
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public HubDto updateHub(UUID id, HubDto req) {
        Hub hub = hubRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hub", "id", id));
        if (req.getName() != null) hub.setName(req.getName());
        if (req.getAddress() != null) hub.setAddress(req.getAddress());
        if (req.getCity() != null) hub.setCity(req.getCity());
        if (req.getState() != null) hub.setState(req.getState());
        if (req.getContact() != null) hub.setContact(req.getContact());
        hub = hubRepository.save(hub);
        auditLogService.log("UPDATE_HUB", "Hub", hub.getId());
        return toDto(hub);
    }

    @Transactional
    public void deleteHub(UUID id) {
        Hub hub = hubRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hub", "id", id));
        hub.setDeleted(true); hub.setActive(false);
        hubRepository.save(hub);
        auditLogService.log("DELETE_HUB", "Hub", id);
    }

    private HubDto toDto(Hub h) {
        return HubDto.builder().id(h.getId()).name(h.getName()).code(h.getCode())
                .address(h.getAddress()).city(h.getCity()).state(h.getState())
                .contact(h.getContact()).active(h.isActive()).createdAt(h.getCreatedAt()).build();
    }
}
