package com.findme.user.dto;

import com.findme.user.entity.Role;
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
public class UserDto {

    private UUID id;
    private String fullName;
    private String email;
    private String mobile;
    private Role role;
    private UUID companyId;
    private String companyName;
    private UUID branchId;
    private String branchName;
    private UUID hubId;
    private String avatarUrl;
    private boolean active;
    private boolean emailVerified;
    private Instant lastLoginAt;
    private Instant createdAt;
}
