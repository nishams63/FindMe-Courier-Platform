package com.findme.company;

import com.findme.common.ApiResponse;
import com.findme.common.PagedResponse;
import com.findme.company.dto.CompanyDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/companies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Company Management", description = "Super Admin - Manage tenant companies")
public class CompanyController {

    private final CompanyService companyService;

    @PostMapping
    @Operation(summary = "Create a new company (tenant)")
    public ResponseEntity<ApiResponse<CompanyDto>> create(@RequestBody CompanyDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Company created", companyService.createCompany(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get company by ID")
    public ResponseEntity<ApiResponse<CompanyDto>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(companyService.getCompanyById(id)));
    }

    @GetMapping
    @Operation(summary = "List all companies")
    public ResponseEntity<ApiResponse<PagedResponse<CompanyDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(companyService.getCompanies(page, size, search)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update company details")
    public ResponseEntity<ApiResponse<CompanyDto>> update(
            @PathVariable UUID id, @RequestBody CompanyDto request) {
        return ResponseEntity.ok(ApiResponse.success("Company updated",
                companyService.updateCompany(id, request)));
    }
}
