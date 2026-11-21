package com.outagewatch.subscriber.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private final String secret = "test-secret-key-that-is-at-least-256-bits-long-for-hmac-sha256-compliance";
    private final long expirationMs = 3600000;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(secret, expirationMs);
    }

    @Test
    void shouldGenerateAndValidateValidToken() {
        UUID userId = UUID.randomUUID();
        String email = "resident@example.com";
        String area = "Koramangala";

        String token = jwtService.generateToken(userId, email, area);

        assertNotNull(token);
        assertTrue(jwtService.validateToken(token));
        assertEquals(userId, jwtService.getUserId(token));
        assertEquals(email, jwtService.getEmail(token));
        assertEquals(area, jwtService.getArea(token));
    }

    @Test
    void shouldRejectInvalidToken() {
        assertFalse(jwtService.validateToken("invalid.jwt.token"));
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtService shortLivedService = new JwtService(secret, -1000);
        String expiredToken = shortLivedService.generateToken(UUID.randomUUID(), "a@b.com", "Area1");
        assertFalse(jwtService.validateToken(expiredToken));
    }
}
