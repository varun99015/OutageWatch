package com.outagewatch.subscriber.dto;

import com.outagewatch.subscriber.entity.User;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String area) {

    public UserResponse(User user) {
        this(user.getId(), user.getEmail(), user.getArea());
    }
}
