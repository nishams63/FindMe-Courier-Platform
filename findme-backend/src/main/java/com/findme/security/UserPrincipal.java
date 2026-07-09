package com.findme.security;

import lombok.Getter;

import java.util.List;
import java.util.UUID;

/**
 * Lightweight principal stored in the SecurityContext after JWT authentication.
 * Avoids loading the full User entity on every request.
 */
@Getter
public class UserPrincipal {
    private final UUID userId;
    private final UUID companyId;
    private final String email;
    private final String role;
    private final UUID branchId;
    private final Integer tokenVersion;
    private final List<String> permissions;

    // Legacy constructor for backward compatibility
    public UserPrincipal(UUID userId, UUID companyId, String email, String role) {
        this.userId = userId;
        this.companyId = companyId;
        this.email = email;
        this.role = role;
        this.branchId = null;
        this.tokenVersion = 1;
        this.permissions = List.of();
    }

    // New detailed constructor
    public UserPrincipal(UUID userId, UUID companyId, String email, String role, UUID branchId, Integer tokenVersion, List<String> permissions) {
        this.userId = userId;
        this.companyId = companyId;
        this.email = email;
        this.role = role;
        this.branchId = branchId;
        this.tokenVersion = tokenVersion;
        this.permissions = permissions != null ? permissions : List.of();
    }
}
