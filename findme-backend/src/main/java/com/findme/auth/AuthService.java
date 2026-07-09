package com.findme.auth;

import com.findme.auth.dto.*;
import com.findme.common.audit.AuditLogService;
import com.findme.common.exception.BadRequestException;
import com.findme.common.exception.UnauthorizedException;
import com.findme.security.JwtTokenProvider;
import com.findme.user.UserRepository;
import com.findme.user.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtTokenProvider tokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final com.findme.user.UserService userService;

    // Optional — null when Redis is not configured (dev profile)
    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    public AuthService(UserRepository userRepository,
                       JwtTokenProvider tokenProvider,
                       PasswordEncoder passwordEncoder,
                       AuditLogService auditLogService,
                       com.findme.user.UserService userService) {
        this.userRepository = userRepository;
        this.tokenProvider = tokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
        this.userService = userService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress) {
        User user = userRepository.findByEmailAndDeletedFalse(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!user.isActive()) {
            throw new UnauthorizedException("Account is deactivated. Contact your administrator.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        // Update last login info
        user.setLastLoginAt(Instant.now());
        user.setLastLoginIp(ipAddress);
        userRepository.save(user);

        // Generate tokens
        java.util.List<String> permissions = userService.getPermissionsForUser(user.getId(), user.getRole());
        String accessToken = tokenProvider.generateAccessToken(
                user.getId(),
                user.getCompany().getId(),
                user.getRole().name(),
                user.getEmail(),
                permissions,
                user.getBranchId(),
                1
        );
        String refreshToken = tokenProvider.generateRefreshToken(user.getId());

        // Store refresh token in Redis (if available)
        if (redisTemplate != null) {
            String redisKey = "refresh_token:" + user.getId();
            redisTemplate.opsForValue().set(redisKey, refreshToken, Duration.ofDays(7));
        }

        // Audit log
        auditLogService.log("LOGIN", "User", user.getId());

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(900) // 15 minutes in seconds
                .user(LoginResponse.UserInfo.builder()
                        .id(user.getId())
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .role(user.getRole().name())
                        .companyId(user.getCompany().getId())
                        .companyName(user.getCompany().getName())
                        .branchId(user.getBranchId())
                        .avatarUrl(user.getAvatarUrl())
                        .build())
                .build();
    }

    public LoginResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!tokenProvider.validateToken(token)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        UUID userId = tokenProvider.getUserIdFromToken(token);

        // Verify token exists in Redis (if Redis is available)
        if (redisTemplate != null) {
            String redisKey = "refresh_token:" + userId;
            Object storedToken = redisTemplate.opsForValue().get(redisKey);
            if (storedToken == null || !token.equals(storedToken.toString())) {
                throw new UnauthorizedException("Refresh token has been revoked");
            }
        }

        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        if (!user.isActive()) {
            throw new UnauthorizedException("Account is deactivated");
        }

        // Generate new tokens (token rotation)
        java.util.List<String> permissions = userService.getPermissionsForUser(user.getId(), user.getRole());
        String newAccessToken = tokenProvider.generateAccessToken(
                user.getId(),
                user.getCompany().getId(),
                user.getRole().name(),
                user.getEmail(),
                permissions,
                user.getBranchId(),
                1
        );
        String newRefreshToken = tokenProvider.generateRefreshToken(user.getId());

        // Update refresh token in Redis (if available)
        if (redisTemplate != null) {
            String redisKey = "refresh_token:" + userId;
            redisTemplate.opsForValue().set(redisKey, newRefreshToken, Duration.ofDays(7));
        }

        return LoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(900)
                .user(LoginResponse.UserInfo.builder()
                        .id(user.getId())
                        .fullName(user.getFullName())
                        .email(user.getEmail())
                        .role(user.getRole().name())
                        .companyId(user.getCompany().getId())
                        .companyName(user.getCompany().getName())
                        .branchId(user.getBranchId())
                        .avatarUrl(user.getAvatarUrl())
                        .build())
                .build();
    }

    public void logout(UUID userId) {
        // Remove refresh token from Redis (if available)
        if (redisTemplate != null) {
            String redisKey = "refresh_token:" + userId;
            redisTemplate.delete(redisKey);
        }

        auditLogService.log("LOGOUT", "User", userId);
        log.info("User {} logged out", userId);
    }

    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmailAndDeletedFalse(request.getEmail())
                .orElse(null);

        // Always return success to prevent email enumeration
        if (user == null) {
            log.warn("Forgot password requested for non-existent email: {}", request.getEmail());
            return;
        }

        // Generate OTP and store in Redis (if available)
        String otp = String.format("%06d", new java.util.Random().nextInt(999999));
        if (redisTemplate != null) {
            String otpKey = "otp:" + user.getEmail();
            redisTemplate.opsForValue().set(otpKey, otp, Duration.ofMinutes(10));
        }

        // TODO: Send OTP via email/SMS
        log.info("OTP generated for {}: {} (implement email sending)", user.getEmail(), otp);

        auditLogService.log("FORGOT_PASSWORD", "User", user.getId());
    }

    @Transactional
    public void resetPassword(String email, String otp, String newPassword) {
        // Verify OTP (if Redis is available)
        if (redisTemplate != null) {
            String otpKey = "otp:" + email;
            Object storedOtp = redisTemplate.opsForValue().get(otpKey);
            if (storedOtp == null || !otp.equals(storedOtp.toString())) {
                throw new BadRequestException("Invalid or expired OTP");
            }
        }

        User user = userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Cleanup Redis (if available)
        if (redisTemplate != null) {
            redisTemplate.delete("otp:" + email);
            redisTemplate.delete("refresh_token:" + user.getId());
        }

        auditLogService.log("RESET_PASSWORD", "User", user.getId());
    }
}
