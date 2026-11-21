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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EntityExistsException("Email already registered: " + request.email());
        }
        User user = new User(
                request.email(),
                passwordEncoder.encode(request.password()),
                request.area()
        );
        User saved = userRepository.save(user);
        return new UserResponse(saved);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getArea());
        long expiresIn = jwtService.getExpirationMs() / 1000;
        return new AuthResponse(token, "Bearer", expiresIn, user.getId().toString());
    }

    public UserResponse getUser(UUID id) {
        return userRepository.findById(id)
                .map(UserResponse::new)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + id));
    }
}
