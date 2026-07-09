package com.findme.user;

import com.findme.common.PagedResponse;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.security.SecurityUtils;
import com.findme.user.dto.CreateUserRequest;
import com.findme.user.dto.UpdateUserRequest;
import com.findme.user.dto.UserDto;
import com.findme.user.entity.Role;
import com.findme.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();

        // Check for duplicate email within company
        if (userRepository.existsByEmailAndCompanyIdAndDeletedFalse(request.getEmail(), companyId)) {
            throw new BadRequestException("A user with this email already exists in your company");
        }

        Company company = companyRepository.findByIdAndDeletedFalse(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company", "id", companyId));

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .mobile(request.getMobile())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .company(company)
                .branchId(request.getBranchId())
                .hubId(request.getHubId())
                .active(true)
                .build();

        user = userRepository.save(user);
        auditLogService.log("CREATE_USER", "User", user.getId(), null, request);

        log.info("Created user {} with role {} for company {}", user.getId(), user.getRole(), companyId);
        return toDto(user);
    }

    @Transactional(readOnly = true)
    public UserDto getUserById(UUID userId) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Multi-tenant check
        if (!user.getCompany().getId().equals(companyId) && !SecurityUtils.hasRole("SUPER_ADMIN")) {
            throw new ResourceNotFoundException("User", "id", userId);
        }

        return toDto(user);
    }

    @Transactional(readOnly = true)
    public PagedResponse<UserDto> getUsers(int page, int size, String search,
                                            Role role, UUID branchId, String sortBy) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        Sort sort = Sort.by(Sort.Direction.DESC, sortBy != null ? sortBy : "createdAt");
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<User> users;
        if (search != null && !search.isBlank()) {
            users = userRepository.searchByCompanyId(companyId, search.trim(), pageable);
        } else if (role != null) {
            users = userRepository.findAllByCompanyIdAndRole(companyId, role, pageable);
        } else if (branchId != null) {
            users = userRepository.findAllByCompanyIdAndBranchId(companyId, branchId, pageable);
        } else {
            users = userRepository.findAllByCompanyId(companyId, pageable);
        }

        return PagedResponse.of(
                users.getContent().stream().map(this::toDto).toList(),
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages()
        );
    }

    @Transactional
    public UserDto updateUser(UUID userId, UpdateUserRequest request) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (!user.getCompany().getId().equals(companyId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }

        UserDto oldUser = toDto(user);

        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getEmail() != null) user.setEmail(request.getEmail());
        if (request.getMobile() != null) user.setMobile(request.getMobile());
        if (request.getRole() != null) user.setRole(request.getRole());
        if (request.getBranchId() != null) user.setBranchId(request.getBranchId());
        if (request.getHubId() != null) user.setHubId(request.getHubId());
        if (request.getActive() != null) user.setActive(request.getActive());
        if (request.getNewPassword() != null) {
            user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        }

        user = userRepository.save(user);
        auditLogService.log("UPDATE_USER", "User", user.getId(), oldUser, request);

        return toDto(user);
    }

    @Transactional
    public void deleteUser(UUID userId) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (!user.getCompany().getId().equals(companyId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }

        // Soft delete
        user.setDeleted(true);
        user.setActive(false);
        userRepository.save(user);

        auditLogService.log("DELETE_USER", "User", user.getId());
        log.info("Soft-deleted user {}", userId);
    }

    @Transactional
    public void updateDeviceToken(String fcmToken) {
        UUID userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        
        user.setFcmToken(fcmToken);
        userRepository.save(user);
        log.info("Updated FCM token for user {}", userId);
    }

    private UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .mobile(user.getMobile())
                .role(user.getRole())
                .companyId(user.getCompany().getId())
                .companyName(user.getCompany().getName())
                .branchId(user.getBranchId())
                .hubId(user.getHubId())
                .avatarUrl(user.getAvatarUrl())
                .active(user.isActive())
                .emailVerified(user.isEmailVerified())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public java.util.List<String> getPermissionsForUser(UUID userId, Role role) {
        long roleCount = userRepository.countEmployeeRolesByUserId(userId);
        java.util.List<String> permissions = new java.util.ArrayList<>();
        if (roleCount > 0) {
            permissions.addAll(userRepository.findPermissionsFromRolesByUserId(userId));
        } else if (role != null) {
            permissions.addAll(getDefaultPermissionsForRole(role.name()));
        }
        
        // Apply overrides
        java.util.List<String> granted = userRepository.findGrantedPermissionsByUserId(userId);
        java.util.List<String> denied = userRepository.findDeniedPermissionsByUserId(userId);
        
        for (String p : granted) {
            if (!permissions.contains(p)) {
                permissions.add(p);
            }
        }
        permissions.removeAll(denied);
        
        return permissions;
    }

    public static java.util.List<String> getDefaultPermissionsForRole(String role) {
        return switch (role) {
            case "SUPER_ADMIN", "COMPANY_ADMIN" -> java.util.List.of(
                "BOOK_PARCEL", "PICK_UP_PARCEL", "RECEIVE_PARCEL", "DISPATCH_PARCEL", "ASSIGN_PARCEL", 
                "DELIVER_PARCEL", "VERIFY_OTP", "COLLECT_COD", "RECONCILE_COD", "INITIATE_SETTLEMENT", 
                "APPROVE_SETTLEMENT", "VIEW_REPORTS", "MANAGE_USERS", "MANAGE_BRANCHES", "AUDIT_LOGS_VIEW", 
                "SUPPORT_TICKETS"
            );
            case "HUB_MANAGER" -> java.util.List.of(
                "RECEIVE_PARCEL", "DISPATCH_PARCEL", "ASSIGN_PARCEL", "VERIFY_OTP", "VIEW_REPORTS", "MANAGE_USERS"
            );
            case "BRANCH_MANAGER" -> java.util.List.of(
                "BOOK_PARCEL", "PICK_UP_PARCEL", "RECEIVE_PARCEL", "DISPATCH_PARCEL", "ASSIGN_PARCEL", 
                "VERIFY_OTP", "RECONCILE_COD", "INITIATE_SETTLEMENT", "VIEW_REPORTS", "MANAGE_USERS"
            );
            case "ACCOUNTANT" -> java.util.List.of(
                "RECONCILE_COD", "INITIATE_SETTLEMENT", "APPROVE_SETTLEMENT", "VIEW_REPORTS"
            );
            case "DELIVERY_AGENT" -> java.util.List.of(
                "PICK_UP_PARCEL", "DELIVER_PARCEL", "VERIFY_OTP", "COLLECT_COD"
            );
            case "SELLER" -> java.util.List.of(
                "BOOK_PARCEL"
            );
            default -> java.util.List.of();
        };
    }
}
