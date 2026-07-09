package com.findme.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.findme.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * Async audit logging service. Logs user actions with old/new values,
 * IP address, and user-agent. Runs in a separate thread to avoid
 * impacting request latency.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Async
    public void log(String action, String entityType, UUID entityId,
                    Object oldValue, Object newValue) {
        try {
            UUID companyId = SecurityUtils.getCurrentCompanyId();
            UUID userId = SecurityUtils.getCurrentUserId();

            String ipAddress = null;
            String device = null;

            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                ipAddress = getClientIp(request);
                device = request.getHeader("User-Agent");
            }

            AuditLog auditLog = AuditLog.builder()
                    .companyId(companyId)
                    .userId(userId)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .oldValue(oldValue != null ? objectMapper.writeValueAsString(oldValue) : null)
                    .newValue(newValue != null ? objectMapper.writeValueAsString(newValue) : null)
                    .ipAddress(ipAddress)
                    .device(device != null && device.length() > 200 ?
                            device.substring(0, 200) : device)
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to save audit log for action: {} on {}", action, entityType, e);
        }
    }

    public void log(String action, String entityType, UUID entityId) {
        log(action, entityType, entityId, null, null);
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }
}
