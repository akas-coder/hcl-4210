package com.akash.splitify.core_service.controller;

import com.akash.splitify.core_service.dto.AuthResponse;
import com.akash.splitify.core_service.dto.ForgotPasswordRequest;
import com.akash.splitify.core_service.dto.LoginRequest;
import com.akash.splitify.core_service.dto.RegisterRequest;
import com.akash.splitify.core_service.dto.ResetPasswordRequest;
import com.akash.splitify.core_service.dto.UserRequest;
import com.akash.splitify.core_service.dto.VerifyOtpRequest;
import com.akash.splitify.core_service.service.AuthService;
import com.akash.splitify.core_service.service.JwtService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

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

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.sendPasswordResetOtp(request.getEmail());
        return Map.of("message", "OTP sent to your registered email");
    }

    @PostMapping("/verify-otp")
    public Map<String, Object> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        authService.verifyPasswordResetOtp(request.getEmail(), request.getOtp());
        return Map.of("valid", true, "message", "OTP verified");
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.getEmail(), request.getOtp(), request.getNewPassword());
        return Map.of("message", "Password updated successfully. You can now sign in.");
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
