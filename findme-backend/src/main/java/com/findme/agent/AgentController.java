package com.findme.agent;

import com.findme.agent.dto.AgentProfileDto;
import com.findme.agent.dto.CreateAgentRequest;
import com.findme.agent.entity.AgentStatus;
import com.findme.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/v1/agents")
@RequiredArgsConstructor
@Tag(name = "Agent Management", description = "Delivery Agent profiles and status")
public class AgentController {

    private final AgentService agentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER')")
    @Operation(summary = "Create a new Delivery Agent")
    public ResponseEntity<ApiResponse<AgentProfileDto>> createAgent(
            @Valid @RequestBody CreateAgentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Agent created successfully", agentService.createAgent(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN')")
    @Operation(summary = "Get all agents in the company")
    public ResponseEntity<ApiResponse<List<AgentProfileDto>>> getAgents() {
        return ResponseEntity.ok(ApiResponse.success(agentService.getAgentsByCompany()));
    }

    @GetMapping("/branch/{branchId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COMPANY_ADMIN', 'BRANCH_MANAGER')")
    @Operation(summary = "Get agents by branch")
    public ResponseEntity<ApiResponse<List<AgentProfileDto>>> getAgentsByBranch(@PathVariable UUID branchId) {
        return ResponseEntity.ok(ApiResponse.success(agentService.getAgentsByBranch(branchId)));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('DELIVERY_AGENT', 'BRANCH_MANAGER')")
    @Operation(summary = "Update agent status (Available, On Duty, Offline)")
    public ResponseEntity<ApiResponse<AgentProfileDto>> updateStatus(
            @PathVariable UUID id, @RequestBody Map<String, String> request) {
        AgentStatus newStatus = AgentStatus.valueOf(request.get("status").toUpperCase());
        return ResponseEntity.ok(ApiResponse.success("Status updated", agentService.updateStatus(id, newStatus)));
    }
}
