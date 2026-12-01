package com.outagewatch.gateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationFilterTest {

    private JwtAuthenticationFilter filter;
    private final String secret = "test-secret-key-that-is-at-least-256-bits-long-for-hmac-sha256-compliance";
    private SecretKey secretKey;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(secret);
        secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    private String createToken(UUID userId, String area, long expirationOffsetMs) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationOffsetMs);
        return Jwts.builder()
                .subject(userId.toString())
                .claim("area", area)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    @Test
    void publicEndpoints_ShouldBypassAuthentication() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean chainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            chainExecuted.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(chainExecuted.get());
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    void publicEndpointRegister_ShouldBypassAuthentication() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/auth/register").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean chainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            chainExecuted.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(chainExecuted.get());
    }

    @Test
    void protectedEndpoint_MissingToken_ShouldReturn401() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/reports").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void protectedEndpoint_InvalidToken_ShouldReturn401() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/reports")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void protectedEndpoint_ExpiredToken_ShouldReturn401() {
        String expiredToken = createToken(UUID.randomUUID(), "Koramangala", -10000);
        MockServerHttpRequest request = MockServerHttpRequest.get("/reports")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void protectedEndpoint_ValidToken_ShouldPassAndForwardHeaders() {
        UUID userId = UUID.randomUUID();
        String validToken = createToken(userId, "Indiranagar", 60000);

        MockServerHttpRequest request = MockServerHttpRequest.get("/reports")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + validToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean chainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            chainExecuted.set(true);
            assertEquals(userId.toString(), ex.getRequest().getHeaders().getFirst("X-User-Id"));
            assertEquals("Indiranagar", ex.getRequest().getHeaders().getFirst("X-User-Area"));
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(chainExecuted.get());
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    void corsPreflightOptions_ShouldBypassAuthentication() {
        MockServerHttpRequest request = MockServerHttpRequest.options("/reports").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean chainExecuted = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            chainExecuted.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(chainExecuted.get());
        assertNull(exchange.getResponse().getStatusCode());
    }
}
