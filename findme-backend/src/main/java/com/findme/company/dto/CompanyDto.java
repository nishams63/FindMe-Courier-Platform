package com.findme.company.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyDto {
    private UUID id;
    private String name;
    private String code;
    private String domain;
    private String address;
    private String city;
    private String state;
    private String phone;
    private String email;
    private String gstNumber;
    private String logoUrl;
    private String planType;
    private boolean active;
    private Instant createdAt;
}
