package com.outagewatch.subscriber.controller;

import com.outagewatch.subscriber.dto.UserResponse;
import com.outagewatch.subscriber.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/subscribers")
public class SubscriberController {

    private final AuthService authService;

    public SubscriberController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getSubscriber(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(authService.getUser(id));
    }
}
