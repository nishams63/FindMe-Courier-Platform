package com.findme.hub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class HubDto {
    private UUID id;
    @NotBlank(message = "Hub name is required") @Size(max = 200)
    private String name;
    @NotBlank(message = "Hub code is required") @Size(max = 20)
    private String code;
    private String address;
    private String city;
    private String state;
    private String contact;
    private boolean active;
    private long branchCount;
    private java.time.Instant createdAt;
}
