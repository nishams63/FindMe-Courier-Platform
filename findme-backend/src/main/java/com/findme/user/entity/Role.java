package com.findme.user.entity;

/**
 * User roles with hierarchical permissions.
 * SUPER_ADMIN > COMPANY_ADMIN > HUB_MANAGER > BRANCH_MANAGER > ACCOUNTANT > DELIVERY_AGENT > SELLER
 */
public enum Role {
    SUPER_ADMIN,
    COMPANY_ADMIN,
    HUB_MANAGER,
    BRANCH_MANAGER,
    DELIVERY_AGENT,
    SELLER,
    ACCOUNTANT
}
