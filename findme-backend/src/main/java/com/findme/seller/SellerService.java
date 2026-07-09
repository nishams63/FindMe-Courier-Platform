package com.findme.seller;

import com.findme.common.PagedResponse;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.security.SecurityUtils;
import com.findme.seller.dto.SellerDto;
import com.findme.seller.entity.Seller;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class SellerService {
    private final SellerRepository sellerRepository;
    private final CompanyRepository companyRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public SellerDto createSeller(SellerDto req) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Company company = companyRepository.findByIdAndDeletedFalse(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", companyId));
        Seller seller = Seller.builder().company(company).name(req.getName()).mobile(req.getMobile())
                .email(req.getEmail()).gstNumber(req.getGstNumber()).bankAccount(req.getBankAccount())
                .ifscCode(req.getIfscCode()).upiId(req.getUpiId()).address(req.getAddress())
                .city(req.getCity()).state(req.getState()).pincode(req.getPincode()).build();
        seller = sellerRepository.save(seller);
        auditLogService.log("CREATE_SELLER", "Seller", seller.getId(), null, req);
        return toDto(seller);
    }

    @Transactional(readOnly = true)
    public SellerDto getSellerById(UUID id) {
        Seller s = sellerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", "id", id));
        return toDto(s);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SellerDto> getSellers(int page, int size, String search) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Seller> sellers = (search != null && !search.isBlank())
                ? sellerRepository.search(companyId, search.trim(), pageable)
                : sellerRepository.findAllByCompanyId(companyId, pageable);
        return PagedResponse.of(sellers.getContent().stream().map(this::toDto).toList(),
                sellers.getNumber(), sellers.getSize(), sellers.getTotalElements(), sellers.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<SellerDto> getAllSellersList() {
        return sellerRepository.findAllListByCompanyId(SecurityUtils.getCurrentCompanyId())
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public SellerDto updateSeller(UUID id, SellerDto req) {
        Seller s = sellerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", "id", id));
        if (req.getName() != null) s.setName(req.getName());
        if (req.getMobile() != null) s.setMobile(req.getMobile());
        if (req.getEmail() != null) s.setEmail(req.getEmail());
        if (req.getGstNumber() != null) s.setGstNumber(req.getGstNumber());
        if (req.getBankAccount() != null) s.setBankAccount(req.getBankAccount());
        if (req.getIfscCode() != null) s.setIfscCode(req.getIfscCode());
        if (req.getUpiId() != null) s.setUpiId(req.getUpiId());
        if (req.getAddress() != null) s.setAddress(req.getAddress());
        if (req.getCity() != null) s.setCity(req.getCity());
        if (req.getState() != null) s.setState(req.getState());
        if (req.getPincode() != null) s.setPincode(req.getPincode());
        s = sellerRepository.save(s);
        auditLogService.log("UPDATE_SELLER", "Seller", s.getId());
        return toDto(s);
    }

    @Transactional
    public void deleteSeller(UUID id) {
        Seller s = sellerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", "id", id));
        s.setDeleted(true); s.setActive(false);
        sellerRepository.save(s);
        auditLogService.log("DELETE_SELLER", "Seller", id);
    }

    private SellerDto toDto(Seller s) {
        return SellerDto.builder().id(s.getId()).name(s.getName()).mobile(s.getMobile())
                .email(s.getEmail()).gstNumber(s.getGstNumber()).bankAccount(s.getBankAccount())
                .ifscCode(s.getIfscCode()).upiId(s.getUpiId()).address(s.getAddress())
                .city(s.getCity()).state(s.getState()).pincode(s.getPincode())
                .active(s.isActive()).createdAt(s.getCreatedAt()).build();
    }
}
