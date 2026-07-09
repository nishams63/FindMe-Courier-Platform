package com.findme.hub.entity;

import com.findme.common.BaseEntity;
import com.findme.company.entity.Company;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hubs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Hub extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "contact", length = 20)
    private String contact;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
