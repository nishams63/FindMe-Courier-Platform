package com.findme.tenant;

import java.util.UUID;

/**
 * Thread-local context for multi-tenant data isolation.
 * Set by JwtAuthenticationFilter after token validation.
 * Used by repositories/services to filter data by company.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_COMPANY_ID = new ThreadLocal<>();
    private static final ThreadLocal<UUID> CURRENT_USER_ID = new ThreadLocal<>();

    private TenantContext() {}

    public static UUID getCompanyId() {
        return CURRENT_COMPANY_ID.get();
    }

    public static void setCompanyId(UUID companyId) {
        CURRENT_COMPANY_ID.set(companyId);
    }

    public static UUID getUserId() {
        return CURRENT_USER_ID.get();
    }

    public static void setUserId(UUID userId) {
        CURRENT_USER_ID.set(userId);
    }

    public static void clear() {
        CURRENT_COMPANY_ID.remove();
        CURRENT_USER_ID.remove();
    }
}
