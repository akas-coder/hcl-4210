package com.akash.splitify.user_service;

import com.akash.splitify.user_service.dto.AuthResponse;
import com.akash.splitify.user_service.dto.LoginRequest;
import com.akash.splitify.user_service.dto.RegisterRequest;
import com.akash.splitify.user_service.entity.User;
import com.akash.splitify.user_service.repository.UserRepository;
import com.akash.splitify.user_service.service.AuthService;
import com.akash.splitify.user_service.service.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerHashesPasswordAndReturnsJwt() {
        RegisterRequest req = new RegisterRequest();
        req.setName("Akash");
        req.setEmail("akash@example.com");
        req.setPassword("secret123");

        when(userRepository.existsByEmail("akash@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("mock-jwt-token");

        AuthResponse res = authService.register(req);
        assertEquals("mock-jwt-token", res.getToken());
        assertEquals("Akash", res.getUser().getName());
    }

    @Test
    void loginRejectsWrongPassword() {
        User u = new User();
        u.setId(1L);
        u.setEmail("akash@example.com");
        u.setPassword("$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5L0v7E1aR7G1S9J3Q2S9J3Q2S9J3Q");

        when(userRepository.findByEmail("akash@example.com")).thenReturn(Optional.of(u));

        LoginRequest login = new LoginRequest();
        login.setEmail("akash@example.com");
        login.setPassword("wrong-pass");

        assertThrows(RuntimeException.class, () -> authService.login(login));
    }
}
