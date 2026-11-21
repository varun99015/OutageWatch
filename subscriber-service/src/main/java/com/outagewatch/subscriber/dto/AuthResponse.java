package com.outagewatch.subscriber.dto;

public record AuthResponse(
        String token,
        String type,
        long expiresIn,
        String userId) {}