package com.akash.splitify.user_service.controller;

import com.akash.splitify.user_service.dto.AuthResponse;
import com.akash.splitify.user_service.dto.LoginRequest;
import com.akash.splitify.user_service.dto.RegisterRequest;
import com.akash.splitify.user_service.dto.UserRequest;
import com.akash.splitify.user_service.service.AuthService;
import com.akash.splitify.user_service.service.JwtService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserRequest me(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long resolvedId = userId;
        if (resolvedId == null && authHeader != null && authHeader.startsWith("Bearer ")) {
            resolvedId = jwtService.extractUserId(authHeader.substring(7));
        }
        if (resolvedId == null) {
            throw new RuntimeException("Authentication required");
        }
        return authService.getCurrentUser(resolvedId);
    }
}
