package com.findme.branch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BranchDto {
    private UUID id;
    @NotBlank(message = "Branch name is required")
    @Size(max = 200)
    private String name;
    @NotBlank(message = "Branch code is required")
    @Size(max = 20)
    private String code;
    private UUID hubId;
    private String hubName;
    private String address;
    private String city;
    private String state;
    private String contact;
    private UUID managerId;
    private String managerName;
    private boolean active;
    private java.time.Instant createdAt;
}
