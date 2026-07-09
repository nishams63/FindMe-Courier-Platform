package com.findme.security;

import com.findme.tenant.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Utility class for extracting current user info from the security context.
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static UserPrincipal getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal) {
            return (UserPrincipal) authentication.getPrincipal();
        }
        return null;
    }

    public static UUID getCurrentUserId() {
        UserPrincipal principal = getCurrentUser();
        return principal != null ? principal.getUserId() : TenantContext.getUserId();
    }

    public static UUID getCurrentCompanyId() {
        UserPrincipal principal = getCurrentUser();
        return principal != null ? principal.getCompanyId() : TenantContext.getCompanyId();
    }

    public static String getCurrentRole() {
        UserPrincipal principal = getCurrentUser();
        return principal != null ? principal.getRole() : null;
    }

    public static boolean hasRole(String role) {
        String currentRole = getCurrentRole();
        return currentRole != null && currentRole.equals(role);
    }

    public static boolean isAdmin() {
        String role = getCurrentRole();
        return "SUPER_ADMIN".equals(role) || "COMPANY_ADMIN".equals(role);
    }

    public static UUID getCurrentBranchId() {
        UserPrincipal principal = getCurrentUser();
        return principal != null ? principal.getBranchId() : null;
    }

    public static java.util.List<String> getCurrentPermissions() {
        UserPrincipal principal = getCurrentUser();
        return principal != null ? principal.getPermissions() : java.util.List.of();
    }

    public static boolean hasPermission(String permission) {
        UserPrincipal principal = getCurrentUser();
        if (principal == null) return false;
        return principal.getPermissions().contains(permission);
    }
}
