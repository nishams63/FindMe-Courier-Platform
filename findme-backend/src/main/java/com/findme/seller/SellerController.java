package com.findme.seller;

import com.findme.common.ApiResponse;
import com.findme.common.PagedResponse;
import com.findme.seller.dto.SellerDto;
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

@RestController @RequestMapping("/v1/sellers") @RequiredArgsConstructor
@Tag(name = "Seller Management", description = "CRUD operations for sellers")
public class SellerController {
    private final SellerService sellerService;

    @PostMapping @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Register a new seller")
    public ResponseEntity<ApiResponse<SellerDto>> create(@Valid @RequestBody SellerDto req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Seller created", sellerService.createSeller(req)));
    }

    @GetMapping("/{id}") @Operation(summary = "Get seller by ID")
    public ResponseEntity<ApiResponse<SellerDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getSellerById(id)));
    }

    @GetMapping @Operation(summary = "List sellers with pagination and search")
    public ResponseEntity<ApiResponse<PagedResponse<SellerDto>>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getSellers(page, size, search)));
    }

    @GetMapping("/all") @Operation(summary = "Get all sellers (for dropdowns)")
    public ResponseEntity<ApiResponse<List<SellerDto>>> listAll() {
        return ResponseEntity.ok(ApiResponse.success(sellerService.getAllSellersList()));
    }

    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Update seller details")
    public ResponseEntity<ApiResponse<SellerDto>> update(@PathVariable UUID id, @Valid @RequestBody SellerDto req) {
        return ResponseEntity.ok(ApiResponse.success("Seller updated", sellerService.updateSeller(id, req)));
    }

    @DeleteMapping("/{id}") @PreAuthorize("hasAnyRole('SUPER_ADMIN','COMPANY_ADMIN')")
    @Operation(summary = "Soft delete a seller")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        sellerService.deleteSeller(id);
        return ResponseEntity.ok(ApiResponse.success("Seller deleted", null));
    }
}
