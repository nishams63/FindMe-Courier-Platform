package com.findme.branch;

import com.findme.branch.dto.BranchDto;
import com.findme.common.ApiResponse;
import com.findme.common.PagedResponse;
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

@RestController @RequestMapping("/v1/branches") @RequiredArgsConstructor
@Tag(name = "Branch Management", description = "CRUD operations for branches")
public class BranchController {
    private final BranchService branchService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN')")
    @Operation(summary = "Create a new branch")
    public ResponseEntity<ApiResponse<BranchDto>> create(@Valid @RequestBody BranchDto req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Branch created", branchService.createBranch(req)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get branch by ID")
    public ResponseEntity<ApiResponse<BranchDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(branchService.getBranchById(id)));
    }

    @GetMapping
    @Operation(summary = "List branches with pagination and filters")
    public ResponseEntity<ApiResponse<PagedResponse<BranchDto>>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search, @RequestParam(required = false) UUID hubId) {
        return ResponseEntity.ok(ApiResponse.success(branchService.getBranches(page, size, search, hubId)));
    }

    @GetMapping("/all")
    @Operation(summary = "Get all branches as a flat list (for dropdowns)")
    public ResponseEntity<ApiResponse<List<BranchDto>>> listAll() {
        return ResponseEntity.ok(ApiResponse.success(branchService.getAllBranchesList()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN','HUB_MANAGER')")
    @Operation(summary = "Update branch")
    public ResponseEntity<ApiResponse<BranchDto>> update(@PathVariable UUID id, @Valid @RequestBody BranchDto req) {
        return ResponseEntity.ok(ApiResponse.success("Branch updated", branchService.updateBranch(id, req)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN')")
    @Operation(summary = "Soft delete a branch")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        branchService.deleteBranch(id);
        return ResponseEntity.ok(ApiResponse.success("Branch deleted", null));
    }
}
