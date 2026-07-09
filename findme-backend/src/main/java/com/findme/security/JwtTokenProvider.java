package com.findme.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

/**
 * JWT token provider for generating, validating, and parsing access/refresh tokens.
 * Access tokens contain userId, companyId, and role claims.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long accessTokenExpiration;
    private final long refreshTokenExpiration;

    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiration}") long accessTokenExpiration,
            @Value("${app.jwt.refresh-token-expiration}") long refreshTokenExpiration) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                java.util.Base64.getEncoder().encodeToString(secret.getBytes())));
        this.accessTokenExpiration = accessTokenExpiration;
        this.refreshTokenExpiration = refreshTokenExpiration;
    }

    public String generateAccessToken(UUID userId, UUID companyId, String role, String email) {
        return generateAccessToken(userId, companyId, role, email, java.util.List.of(), null, 1);
    }

    public String generateAccessToken(UUID userId, UUID companyId, String role, String email, java.util.List<String> permissions, UUID branchId, Integer tokenVersion) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiration);

        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("companyId", companyId.toString())
                .claim("role", role)
                .claim("email", email)
                .claim("perms", permissions != null ? permissions : java.util.List.of())
                .claim("tokenVersion", tokenVersion != null ? tokenVersion : 1)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key);

        if (branchId != null) {
            builder.claim("branchId", branchId.toString());
        }

        return builder.compact();
    }

    public String generateRefreshToken(UUID userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + refreshTokenExpiration);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("type", "refresh")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    public UUID getUserIdFromToken(String token) {
        Claims claims = parseClaims(token);
        return UUID.fromString(claims.getSubject());
    }

    public UUID getCompanyIdFromToken(String token) {
        Claims claims = parseClaims(token);
        return UUID.fromString(claims.get("companyId", String.class));
    }

    public String getRoleFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("role", String.class);
    }

    public String getEmailFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("email", String.class);
    }

    public java.util.List<String> getPermissionsFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("perms", java.util.List.class);
    }

    public UUID getBranchIdFromToken(String token) {
        Claims claims = parseClaims(token);
        String branchIdStr = claims.get("branchId", String.class);
        return branchIdStr != null ? UUID.fromString(branchIdStr) : null;
    }

    public Integer getTokenVersionFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("tokenVersion", Integer.class);
    }

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("JWT token is unsupported: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        } catch (JwtException e) {
            log.error("JWT validation failed: {}", e.getMessage());
        }
        return false;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
