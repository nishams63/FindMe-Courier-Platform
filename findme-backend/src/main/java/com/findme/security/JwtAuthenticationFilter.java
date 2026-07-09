package com.findme.security;

import com.findme.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * JWT authentication filter that extracts the Bearer token from the Authorization header,
 * validates it, sets the SecurityContext, and populates the TenantContext.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        try {
            String authHeader = request.getHeader("Authorization");
            log.info("[DEBUG JWT] Authorization header received: {}", authHeader != null ? "YES (starts with Bearer: " + authHeader.startsWith("Bearer ") + ")" : "NO");
            String jwt = extractJwtFromRequest(request);

            if (StringUtils.hasText(jwt)) {
                boolean isValid = tokenProvider.validateToken(jwt);
                log.info("[DEBUG JWT] validateToken() returned: {}", isValid);
                if (isValid) {
                    try {
                        UUID userId = tokenProvider.getUserIdFromToken(jwt);
                        UUID companyId = tokenProvider.getCompanyIdFromToken(jwt);
                        String role = tokenProvider.getRoleFromToken(jwt);
                        String email = tokenProvider.getEmailFromToken(jwt);
                        log.info("[DEBUG JWT] Parsed claims: userId={}, companyId={}, role={}, email={}", userId, companyId, role, email);

                        // Set tenant context for multi-tenancy
                        TenantContext.setUserId(userId);
                        TenantContext.setCompanyId(companyId);

                        // Extract permissions, branchId, and tokenVersion
                        java.util.List<String> permissions = tokenProvider.getPermissionsFromToken(jwt);
                        if (permissions == null || permissions.isEmpty()) {
                            permissions = com.findme.user.UserService.getDefaultPermissionsForRole(role);
                        }
                        UUID branchId = tokenProvider.getBranchIdFromToken(jwt);
                        Integer tokenVersion = tokenProvider.getTokenVersionFromToken(jwt);
                        if (tokenVersion == null) {
                            tokenVersion = 1;
                        }

                        // Build authorities list
                        java.util.List<SimpleGrantedAuthority> authorities = new java.util.ArrayList<>();
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                        for (String p : permissions) {
                            authorities.add(new SimpleGrantedAuthority("PERMISSION_" + p));
                        }

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        new UserPrincipal(userId, companyId, email, role, branchId, tokenVersion, permissions),
                                        null,
                                        authorities
                                );
                        authentication.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request));

                        SecurityContextHolder.getContext().setAuthentication(authentication);
                        log.info("[DEBUG JWT] SecurityContextHolder populated with authentication: {}", SecurityContextHolder.getContext().getAuthentication() != null);
                    } catch (Exception ex) {
                        log.error("[DEBUG JWT] Exception during parsing claims or setting context", ex);
                        throw ex;
                    }
                }
            } else {
                log.info("[DEBUG JWT] No JWT token found in request headers");
            }
        } catch (Exception ex) {
            log.error("[DEBUG JWT] Could not set user authentication in security context", ex);
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            // Always clean up tenant context
            TenantContext.clear();
        }
    }

    private String extractJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
