package com.findme.company;

import com.findme.common.PagedResponse;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.dto.CompanyDto;
import com.findme.company.entity.Company;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public CompanyDto createCompany(CompanyDto request) {
        if (companyRepository.existsByCodeAndDeletedFalse(request.getCode())) {
            throw new BadRequestException("Company code already exists: " + request.getCode());
        }
        Company company = Company.builder()
                .name(request.getName())
                .code(request.getCode().toUpperCase())
                .domain(request.getDomain())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .phone(request.getPhone())
                .email(request.getEmail())
                .gstNumber(request.getGstNumber())
                .planType(request.getPlanType() != null ?
                        Company.PlanType.valueOf(request.getPlanType()) : Company.PlanType.STARTER)
                .build();
        company = companyRepository.save(company);
        auditLogService.log("CREATE_COMPANY", "Company", company.getId(), null, request);
        return toDto(company);
    }

    @Transactional(readOnly = true)
    public CompanyDto getCompanyById(UUID id) {
        Company company = companyRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", id));
        return toDto(company);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CompanyDto> getCompanies(int page, int size, String search) {
        Page<Company> companies;
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (search != null && !search.isBlank()) {
            companies = companyRepository.searchActive(search.trim(), pageable);
        } else {
            companies = companyRepository.findAllActive(pageable);
        }
        return PagedResponse.of(
                companies.getContent().stream().map(this::toDto).toList(),
                companies.getNumber(), companies.getSize(),
                companies.getTotalElements(), companies.getTotalPages()
        );
    }

    @Transactional
    public CompanyDto updateCompany(UUID id, CompanyDto request) {
        Company company = companyRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", id));
        if (request.getName() != null) company.setName(request.getName());
        if (request.getDomain() != null) company.setDomain(request.getDomain());
        if (request.getAddress() != null) company.setAddress(request.getAddress());
        if (request.getCity() != null) company.setCity(request.getCity());
        if (request.getState() != null) company.setState(request.getState());
        if (request.getPhone() != null) company.setPhone(request.getPhone());
        if (request.getEmail() != null) company.setEmail(request.getEmail());
        if (request.getGstNumber() != null) company.setGstNumber(request.getGstNumber());
        company = companyRepository.save(company);
        auditLogService.log("UPDATE_COMPANY", "Company", company.getId());
        return toDto(company);
    }

    private CompanyDto toDto(Company c) {
        return CompanyDto.builder()
                .id(c.getId()).name(c.getName()).code(c.getCode()).domain(c.getDomain())
                .address(c.getAddress()).city(c.getCity()).state(c.getState())
                .phone(c.getPhone()).email(c.getEmail()).gstNumber(c.getGstNumber())
                .logoUrl(c.getLogoUrl()).planType(c.getPlanType().name())
                .active(c.isActive()).createdAt(c.getCreatedAt())
                .build();
    }
}
