package com.findme.hub;

import com.findme.common.ApiResponse;
import com.findme.common.PagedResponse;
import com.findme.hub.dto.HubDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/v1/hubs") @RequiredArgsConstructor
@Tag(name = "Hub Management", description = "CRUD operations for hubs")
public class HubController {
    private final HubService hubService;

    @PostMapping @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN')")
    @Operation(summary = "Create a new hub")
    public ResponseEntity<ApiResponse<HubDto>> create(@Valid @RequestBody HubDto req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Hub created", hubService.createHub(req)));
    }

    @GetMapping("/{id}") @Operation(summary = "Get hub by ID")
    public ResponseEntity<ApiResponse<HubDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(hubService.getHubById(id)));
    }

    @GetMapping @Operation(summary = "List hubs with pagination and search")
    public ResponseEntity<ApiResponse<PagedResponse<HubDto>>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(hubService.getHubs(page, size, search)));
    }

    @GetMapping("/all") @Operation(summary = "Get all hubs (for dropdowns)")
    public ResponseEntity<ApiResponse<List<HubDto>>> listAll() {
        return ResponseEntity.ok(ApiResponse.success(hubService.getAllHubsList()));
    }

    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN')")
    @Operation(summary = "Update hub")
    public ResponseEntity<ApiResponse<HubDto>> update(@PathVariable UUID id, @Valid @RequestBody HubDto req) {
        return ResponseEntity.ok(ApiResponse.success("Hub updated", hubService.updateHub(id, req)));
    }

    @DeleteMapping("/{id}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN')")
    @Operation(summary = "Soft delete a hub")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        hubService.deleteHub(id);
        return ResponseEntity.ok(ApiResponse.success("Hub deleted", null));
    }
}
