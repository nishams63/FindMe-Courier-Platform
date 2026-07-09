package com.findme.user.entity;

import com.findme.common.BaseEntity;
import com.findme.company.entity.Company;
import jakarta.persistence.*;
import lombok.*;

/**
 * User entity supporting all 7 roles. Each user belongs to a company (tenant)
 * and optionally to a branch.
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email"),
        @Index(name = "idx_user_mobile", columnList = "mobile"),
        @Index(name = "idx_user_company", columnList = "company_id"),
        @Index(name = "idx_user_role", columnList = "role"),
        @Index(name = "idx_user_branch", columnList = "branch_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_email_company",
                columnNames = {"email", "company_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "mobile", length = 20)
    private String mobile;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "branch_id")
    private java.util.UUID branchId;

    @Column(name = "hub_id")
    private java.util.UUID hubId;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "is_email_verified", nullable = false)
    @Builder.Default
    private boolean emailVerified = false;

    @Column(name = "last_login_at")
    private java.time.Instant lastLoginAt;

    @Column(name = "last_login_ip", length = 50)
    private String lastLoginIp;

    @Column(name = "fcm_token", length = 255)
    private String fcmToken;
}
