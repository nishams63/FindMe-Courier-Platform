package com.findme.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private final String secret = "veryLongSecretKeyForJWTTokenGenerationThatMustBeAtLeast256BitsLong2024FindMe";
    private final long accessTokenExpiration = 900000; // 15 mins
    private final long refreshTokenExpiration = 604800000; // 7 days

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(secret, accessTokenExpiration, refreshTokenExpiration);
    }

    @Test
    void testGenerateAccessToken_WithPermissionsAndBranchId() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        String role = "BRANCH_MANAGER";
        String email = "manager@findme.com";
        List<String> permissions = List.of("BOOK_PARCEL", "RECEIVE_PARCEL", "DISPATCH_PARCEL");
        Integer tokenVersion = 1;

        String token = jwtTokenProvider.generateAccessToken(userId, companyId, role, email, permissions, branchId, tokenVersion);

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));

        assertEquals(userId, jwtTokenProvider.getUserIdFromToken(token));
        assertEquals(companyId, jwtTokenProvider.getCompanyIdFromToken(token));
        assertEquals(role, jwtTokenProvider.getRoleFromToken(token));
        assertEquals(email, jwtTokenProvider.getEmailFromToken(token));
        assertEquals(branchId, jwtTokenProvider.getBranchIdFromToken(token));
        assertEquals(tokenVersion, jwtTokenProvider.getTokenVersionFromToken(token));

        List<String> parsedPermissions = jwtTokenProvider.getPermissionsFromToken(token);
        assertNotNull(parsedPermissions);
        assertEquals(3, parsedPermissions.size());
        assertTrue(parsedPermissions.contains("BOOK_PARCEL"));
        assertTrue(parsedPermissions.contains("RECEIVE_PARCEL"));
        assertTrue(parsedPermissions.contains("DISPATCH_PARCEL"));
    }

    @Test
    void testGenerateAccessToken_LegacyCompatibility() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        String role = "DELIVERY_AGENT";
        String email = "agent@findme.com";

        // Generate using legacy method
        String token = jwtTokenProvider.generateAccessToken(userId, companyId, role, email);

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));

        assertEquals(userId, jwtTokenProvider.getUserIdFromToken(token));
        assertEquals(companyId, jwtTokenProvider.getCompanyIdFromToken(token));
        assertEquals(role, jwtTokenProvider.getRoleFromToken(token));
        assertEquals(email, jwtTokenProvider.getEmailFromToken(token));
        assertNull(jwtTokenProvider.getBranchIdFromToken(token));
        assertEquals(1, jwtTokenProvider.getTokenVersionFromToken(token));

        List<String> parsedPermissions = jwtTokenProvider.getPermissionsFromToken(token);
        assertNotNull(parsedPermissions);
        assertTrue(parsedPermissions.isEmpty());
    }
}
