package com.outagewatch.subscriber.service;

import com.outagewatch.subscriber.dto.AuthResponse;
import com.outagewatch.subscriber.dto.LoginRequest;
import com.outagewatch.subscriber.dto.RegisterRequest;
import com.outagewatch.subscriber.dto.UserResponse;
import com.outagewatch.subscriber.entity.User;
import com.outagewatch.subscriber.repository.UserRepository;
import com.outagewatch.subscriber.security.JwtService;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;
    private final UUID sampleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        sampleUser = new User("user@example.com", "hashedPassword", "Indiranagar");
        sampleUser.setId(sampleId);
    }

    @Test
    void register_Success() {
        RegisterRequest req = new RegisterRequest("user@example.com", "secret123", "Indiranagar");
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        UserResponse res = authService.register(req);

        assertNotNull(res);
        assertEquals("user@example.com", res.email());
        assertEquals("Indiranagar", res.area());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_DuplicateEmailThrowsException() {
        RegisterRequest req = new RegisterRequest("user@example.com", "secret123", "Indiranagar");
        when(userRepository.existsByEmail("user@example.com")).thenReturn(true);

        assertThrows(EntityExistsException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_Success() {
        LoginRequest req = new LoginRequest("user@example.com", "secret123");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("secret123", "hashedPassword")).thenReturn(true);
        when(jwtService.generateToken(sampleId, "user@example.com", "Indiranagar")).thenReturn("mock-token");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse res = authService.login(req);

        assertNotNull(res);
        assertEquals("mock-token", res.token());
        assertEquals("Bearer", res.type());
        assertEquals(sampleId.toString(), res.userId());
    }

    @Test
    void login_InvalidPasswordThrowsBadCredentials() {
        LoginRequest req = new LoginRequest("user@example.com", "wrongpassword");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("wrongpassword", "hashedPassword")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(req));
    }

    @Test
    void login_UnknownEmailThrowsBadCredentials() {
        LoginRequest req = new LoginRequest("nobody@example.com", "secret123");
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class, () -> authService.login(req));
    }

    @Test
    void getUser_Found() {
        when(userRepository.findById(sampleId)).thenReturn(Optional.of(sampleUser));

        UserResponse res = authService.getUser(sampleId);

        assertEquals(sampleId, res.id());
        assertEquals("Indiranagar", res.area());
    }

    @Test
    void getUser_NotFoundThrowsException() {
        when(userRepository.findById(sampleId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> authService.getUser(sampleId));
    }
}
