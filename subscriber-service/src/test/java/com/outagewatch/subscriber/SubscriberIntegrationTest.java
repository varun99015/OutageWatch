package com.outagewatch.subscriber;

import com.outagewatch.subscriber.dto.AuthResponse;
import com.outagewatch.subscriber.dto.LoginRequest;
import com.outagewatch.subscriber.dto.RegisterRequest;
import com.outagewatch.subscriber.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SubscriberIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void fullSubscriberFlow_RegisterLoginAndFetch() {
        // 1. Register
        RegisterRequest registerReq = new RegisterRequest("flow@example.com", "password123", "Bellandur");
        ResponseEntity<UserResponse> regResp = restTemplate.postForEntity("/auth/register", registerReq, UserResponse.class);

        assertEquals(HttpStatus.CREATED, regResp.getStatusCode());
        assertNotNull(regResp.getBody());
        UUID userId = regResp.getBody().id();
        assertNotNull(userId);
        assertEquals("Bellandur", regResp.getBody().area());

        // 2. Login
        LoginRequest loginReq = new LoginRequest("flow@example.com", "password123");
        ResponseEntity<AuthResponse> loginResp = restTemplate.postForEntity("/auth/login", loginReq, AuthResponse.class);

        assertEquals(HttpStatus.OK, loginResp.getStatusCode());
        assertNotNull(loginResp.getBody());
        assertNotNull(loginResp.getBody().token());
        assertEquals("Bearer", loginResp.getBody().type());

        // 3. Get Subscriber
        ResponseEntity<UserResponse> getResp = restTemplate.getForEntity("/subscribers/" + userId, UserResponse.class);
        assertEquals(HttpStatus.OK, getResp.getStatusCode());
        assertNotNull(getResp.getBody());
        assertEquals(userId, getResp.getBody().id());
        assertEquals("flow@example.com", getResp.getBody().email());
        assertEquals("Bellandur", getResp.getBody().area());
    }
}
