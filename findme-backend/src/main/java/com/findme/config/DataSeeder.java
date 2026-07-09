package com.findme.config;

import com.findme.company.CompanyRepository;
import com.findme.company.entity.Company;
import com.findme.user.UserRepository;
import com.findme.user.entity.Role;
import com.findme.user.entity.User;
import com.findme.hub.HubRepository;
import com.findme.hub.entity.Hub;
import com.findme.branch.BranchRepository;
import com.findme.branch.entity.Branch;
import com.findme.seller.SellerRepository;
import com.findme.seller.entity.Seller;
import com.findme.agent.AgentRepository;
import com.findme.agent.entity.AgentProfile;
import com.findme.agent.entity.AgentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
@Profile({"dev", "default"})
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final HubRepository hubRepository;
    private final BranchRepository branchRepository;
    private final SellerRepository sellerRepository;
    private final AgentRepository agentRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        log.info("Checking development data seeding...");

        // Ensure the default platform company (code "FINDME") exists
        Company company = companyRepository.findByCodeAndDeletedFalse("FINDME")
                .or(() -> companyRepository.findAll().stream().filter(c -> "FINDME".equalsIgnoreCase(c.getCode())).findFirst())
                .orElseGet(() -> {
                    log.info("Default platform company missing. Creating it...");
                    Company c = Company.builder()
                            .name("Find Me Platform")
                            .code("FINDME")
                            .domain("platform.findme.com")
                            .planType(Company.PlanType.ENTERPRISE)
                            .active(true)
                            .build();
                    return companyRepository.save(c);
                });

        // Clean up any duplicate admin users to avoid NonUniqueResultException
        userRepository.findAll().stream()
                .filter(u -> "admin@findme.com".equalsIgnoreCase(u.getEmail()))
                .skip(1)
                .forEach(u -> {
                    log.info("Deleting duplicate admin user: {}", u.getId());
                    userRepository.delete(u);
                });

        // Ensure super admin user exists
        User admin = userRepository.findByEmailAndDeletedFalse("admin@findme.com")
                .orElseGet(() -> {
                    log.info("Super admin user missing. Creating it...");
                    User u = User.builder()
                            .fullName("Super Admin")
                            .email("admin@findme.com")
                            .passwordHash(passwordEncoder.encode("Admin@123"))
                            .mobile("+91-9999999999")
                            .role(Role.SUPER_ADMIN)
                            .company(company)
                            .active(true)
                            .emailVerified(true)
                            .build();
                    return userRepository.save(u);
                });

        // Update admin's company to match the platform company if it was different
        if (admin.getCompany() == null || !company.getId().equals(admin.getCompany().getId())) {
            log.info("Updating super admin's company reference...");
            admin.setCompany(company);
            userRepository.save(admin);
        }

        // Clean up duplicate company admin
        userRepository.findAll().stream()
                .filter(u -> "company@findme.com".equalsIgnoreCase(u.getEmail()))
                .skip(1)
                .forEach(u -> {
                    log.info("Deleting duplicate company admin: {}", u.getId());
                    userRepository.delete(u);
                });

        // Create company admin
        if (!userRepository.findByEmailAndDeletedFalse("company@findme.com").isPresent()) {
            User companyAdmin = User.builder()
                    .fullName("Company Admin")
                    .email("company@findme.com")
                    .passwordHash(passwordEncoder.encode("Admin@123"))
                    .mobile("+91-9876543211")
                    .role(Role.COMPANY_ADMIN)
                    .company(company)
                    .active(true)
                    .emailVerified(true)
                    .build();
            userRepository.save(companyAdmin);
        }

        // Create Hub
        Hub hub = hubRepository.findAllListByCompanyId(company.getId()).stream()
                .filter(h -> "HUB01".equals(h.getCode()))
                .findFirst()
                .orElseGet(() -> {
                    Hub h = Hub.builder()
                            .company(company)
                            .name("Main Hub")
                            .code("HUB01")
                            .address("Hub Road")
                            .city("Coimbatore")
                            .state("Tamil Nadu")
                            .contact("+91-9876543214")
                            .active(true)
                            .build();
                    return hubRepository.save(h);
                });

        // Create Branch
        Branch branch = branchRepository.findAllListByCompanyId(company.getId()).stream()
                .filter(b -> "YDR".equals(b.getCode()))
                .findFirst()
                .orElseGet(() -> {
                    Branch b = Branch.builder()
                            .company(company)
                            .hub(hub)
                            .name("YDR Branch")
                            .code("YDR")
                            .address("YDR Road")
                            .city("Coimbatore")
                            .state("Tamil Nadu")
                            .contact("+91-9876543215")
                            .active(true)
                            .build();
                    return branchRepository.save(b);
                });

        // Clean up duplicate branch manager
        userRepository.findAll().stream()
                .filter(u -> "branch@findme.com".equalsIgnoreCase(u.getEmail()))
                .skip(1)
                .forEach(u -> {
                    log.info("Deleting duplicate branch manager: {}", u.getId());
                    userRepository.delete(u);
                });

        // Create Branch Manager
        if (!userRepository.findByEmailAndDeletedFalse("branch@findme.com").isPresent()) {
            User branchMgr = User.builder()
                    .fullName("Branch Manager")
                    .email("branch@findme.com")
                    .passwordHash(passwordEncoder.encode("Admin@123"))
                    .mobile("+91-9876543212")
                    .role(Role.BRANCH_MANAGER)
                    .company(company)
                    .branchId(branch.getId())
                    .active(true)
                    .emailVerified(true)
                    .build();
            userRepository.save(branchMgr);
        }

        // Create Seller
        Seller seller = sellerRepository.findAllListByCompanyId(company.getId()).stream()
                .filter(s -> "No seller".equals(s.getName()))
                .findFirst()
                .orElseGet(() -> {
                    Seller s = Seller.builder()
                            .company(company)
                            .name("No seller")
                            .email("seller@findme.com")
                            .mobile("+91-9876543216")
                            .active(true)
                            .build();
                    return sellerRepository.save(s);
                });

        // Clean up duplicate agent
        userRepository.findAll().stream()
                .filter(u -> "agent@findme.com".equalsIgnoreCase(u.getEmail()))
                .skip(1)
                .forEach(u -> {
                    log.info("Deleting duplicate agent user: {}", u.getId());
                    userRepository.delete(u);
                });

        // Create delivery agent
        final Branch finalBranch = branch;
        User agentUser = userRepository.findByEmailAndDeletedFalse("agent@findme.com")
                .orElseGet(() -> User.builder()
                        .email("agent@findme.com")
                        .passwordHash(passwordEncoder.encode("Admin@123"))
                        .mobile("+91-9876543213")
                        .role(Role.DELIVERY_AGENT)
                        .company(company)
                        .active(true)
                        .emailVerified(true)
                        .build());
        agentUser.setFullName("Delivery Agent");
        agentUser.setBranchId(finalBranch.getId());
        agentUser = userRepository.save(agentUser);

        // Create Agent Profile
        final User finalAgentUser = agentUser;
        Optional<AgentProfile> existingProfile = agentRepository.findByUserIdAndDeletedFalse(agentUser.getId());
        if (existingProfile.isEmpty()) {
            AgentProfile agentProfile = AgentProfile.builder()
                    .user(finalAgentUser)
                    .status(AgentStatus.AVAILABLE)
                    .vehicleType("Motorcycle")
                    .vehicleRegistrationNumber("TN-37-AB-1234")
                    .build();
            agentRepository.save(agentProfile);
        } else {
            AgentProfile agentProfile = existingProfile.get();
            agentProfile.setStatus(AgentStatus.AVAILABLE);
            agentRepository.save(agentProfile);
        }

        log.info("Development data seeding complete! Use admin@findme.com / Admin@123 to login.");
    }
}
