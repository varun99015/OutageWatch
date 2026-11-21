package com.outagewatch.subscriber.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.outagewatch.subscriber.config.SecurityConfig;
import com.outagewatch.subscriber.dto.AuthResponse;
import com.outagewatch.subscriber.dto.LoginRequest;
import com.outagewatch.subscriber.dto.RegisterRequest;
import com.outagewatch.subscriber.dto.UserResponse;
import com.outagewatch.subscriber.exception.GlobalExceptionHandler;
import com.outagewatch.subscriber.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @Test
    void register_ReturnsCreated() throws Exception {
        RegisterRequest req = new RegisterRequest("new@example.com", "password123", "Whitefield");
        UserResponse res = new UserResponse(UUID.randomUUID(), "new@example.com", "Whitefield");

        when(authService.register(any())).thenReturn(res);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new@example.com"))
                .andExpect(jsonPath("$.area").value("Whitefield"));
    }

    @Test
    void register_InvalidEmail_ReturnsBadRequest() throws Exception {
        RegisterRequest req = new RegisterRequest("invalid-email", "pass", "Whitefield");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_Success() throws Exception {
        LoginRequest req = new LoginRequest("user@example.com", "password123");
        AuthResponse res = new AuthResponse("sample-token", "Bearer", 86400L, UUID.randomUUID().toString());

        when(authService.login(any())).thenReturn(res);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("sample-token"))
                .andExpect(jsonPath("$.type").value("Bearer"));
    }

    @Test
    void login_BadCredentials_ReturnsUnauthorized() throws Exception {
        LoginRequest req = new LoginRequest("user@example.com", "wrongpassword");

        when(authService.login(any())).thenThrow(new BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }
}
