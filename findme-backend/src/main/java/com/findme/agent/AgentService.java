package com.findme.agent;

import com.findme.agent.dto.AgentProfileDto;
import com.findme.agent.dto.CreateAgentRequest;
import com.findme.agent.entity.AgentProfile;
import com.findme.agent.entity.AgentStatus;
import com.findme.common.exception.ResourceNotFoundException;
import com.findme.security.SecurityUtils;
import com.findme.user.UserRepository;
import com.findme.user.UserService;
import com.findme.user.dto.CreateUserRequest;
import com.findme.user.dto.UserDto;
import com.findme.user.entity.Role;
import com.findme.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AgentService {

    private final AgentRepository agentRepository;
    private final UserService userService;
    private final UserRepository userRepository;

    @Transactional
    public AgentProfileDto createAgent(CreateAgentRequest request) {
        // Create user via UserService
        CreateUserRequest userReq = CreateUserRequest.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .mobile(request.getMobile())
                .password(request.getPassword())
                .role(Role.DELIVERY_AGENT)
                .branchId(request.getBranchId())
                .build();

        UserDto userDto = userService.createUser(userReq);

        User user = userRepository.findByIdAndDeletedFalse(userDto.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userDto.getId()));

        AgentProfile profile = AgentProfile.builder()
                .user(user)
                .status(AgentStatus.OFFLINE)
                .vehicleType(request.getVehicleType())
                .vehicleRegistrationNumber(request.getVehicleRegistrationNumber())
                .build();

        profile = agentRepository.save(profile);
        return toDto(profile);
    }

    @Transactional(readOnly = true)
    public List<AgentProfileDto> getAgentsByCompany() {
        UUID companyId = SecurityUtils.getCurrentCompanyId();
        return agentRepository.findByUserCompanyIdAndDeletedFalse(companyId)
                .stream().map(this::toDto).collect(Collectors.toList());
    }
    
    @Transactional(readOnly = true)
    public List<AgentProfileDto> getAgentsByBranch(UUID branchId) {
        return agentRepository.findByUserBranchIdAndDeletedFalse(branchId)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional
    public AgentProfileDto updateStatus(UUID agentId, AgentStatus newStatus) {
        AgentProfile profile = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent", "id", agentId));
        
        profile.setStatus(newStatus);
        profile = agentRepository.save(profile);
        return toDto(profile);
    }

    private AgentProfileDto toDto(AgentProfile profile) {
        return AgentProfileDto.builder()
                .id(profile.getId())
                .userId(profile.getUser().getId())
                .fullName(profile.getUser().getFullName())
                .email(profile.getUser().getEmail())
                .mobile(profile.getUser().getMobile())
                .branchId(profile.getUser().getBranchId())
                .status(profile.getStatus())
                .vehicleType(profile.getVehicleType())
                .vehicleRegistrationNumber(profile.getVehicleRegistrationNumber())
                .currentLatitude(profile.getCurrentLatitude())
                .currentLongitude(profile.getCurrentLongitude())
                .lastLocationUpdate(profile.getLastLocationUpdate())
                .build();
    }
}
