package com.findme.company.entity;

import com.findme.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Represents a courier company (tenant) in the multi-tenant system.
 * All business entities are scoped to a company via company_id.
 */
@Entity
@Table(name = "companies", indexes = {
        @Index(name = "idx_company_code", columnList = "code", unique = true),
        @Index(name = "idx_company_domain", columnList = "domain", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Company extends BaseEntity {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "code", nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "domain", unique = true, length = 100)
    private String domain;

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "gst_number", length = 20)
    private String gstNumber;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_type", nullable = false, length = 20)
    @Builder.Default
    private PlanType planType = PlanType.STARTER;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    public enum PlanType {
        STARTER, PROFESSIONAL, ENTERPRISE
    }
}
