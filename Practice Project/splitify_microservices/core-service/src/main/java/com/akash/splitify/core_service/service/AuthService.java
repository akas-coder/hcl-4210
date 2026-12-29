package com.akash.splitify.core_service.service;

import com.akash.splitify.core_service.client.NotificationClient;
import com.akash.splitify.core_service.dto.AuthResponse;
import com.akash.splitify.core_service.dto.LoginRequest;
import com.akash.splitify.core_service.dto.RegisterRequest;
import com.akash.splitify.core_service.dto.SendNotificationRequest;
import com.akash.splitify.core_service.dto.UserRequest;
import com.akash.splitify.core_service.entity.PasswordResetOtp;
import com.akash.splitify.core_service.entity.User;
import com.akash.splitify.core_service.exception.ResourceNotFoundException;
import com.akash.splitify.core_service.repository.PasswordResetOtpRepository;
import com.akash.splitify.core_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordResetOtpRepository passwordResetOtpRepository;

    @Autowired
    private NotificationClient notificationClient;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, toDto(saved));
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

        if (user.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, toDto(user));
    }

    public UserRequest getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id " + userId));
        return toDto(user);
    }

    @Transactional
    public void sendPasswordResetOtp(String rawEmail) {
        String email = rawEmail.trim();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with email " + email));

        passwordResetOtpRepository.findTopByEmailIgnoreCaseAndUsedFalseOrderByCreatedAtDesc(user.getEmail())
                .ifPresent(existing -> {
                    existing.setUsed(true);
                    passwordResetOtpRepository.save(existing);
                });

        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
        LocalDateTime now = LocalDateTime.now();

        PasswordResetOtp record = new PasswordResetOtp();
        record.setEmail(user.getEmail());
        record.setOtpCode(otp);
        record.setUsed(false);
        record.setCreatedAt(now);
        record.setExpiresAt(now.plusMinutes(10));
        PasswordResetOtp saved = passwordResetOtpRepository.save(record);

        SendNotificationRequest req = new SendNotificationRequest();
        req.setUserId(user.getId());
        req.setRecipientEmail(user.getEmail());
        req.setType("PASSWORD_RESET_OTP");
        req.setTitle("Password Reset OTP");
        req.setMessage("Your Splitify password reset OTP is " + otp + " (valid for 10 minutes).");
        req.setEmailSubject("Splitify Password Reset OTP");
        req.setEmailBody(
                "Hello " + user.getName() + ",\n\n" +
                "Your OTP to reset your Splitify password is: " + otp + "\n\n" +
                "This OTP is valid for 10 minutes. If you did not request a password reset, please ignore this email."
        );
        req.setSendEmail(true);
        req.setDedupeKey("OTP-" + saved.getId() + "-" + System.currentTimeMillis());
        notificationClient.send(req);
    }

    public void verifyPasswordResetOtp(String rawEmail, String rawOtp) {
        validateActiveOtp(rawEmail, rawOtp);
    }

    @Transactional
    public void resetPassword(String rawEmail, String rawOtp, String newPassword) {
        PasswordResetOtp record = validateActiveOtp(rawEmail, rawOtp);
        User user = userRepository.findByEmail(record.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("No account found with email " + record.getEmail()));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        record.setUsed(true);
        passwordResetOtpRepository.save(record);
    }

    private PasswordResetOtp validateActiveOtp(String rawEmail, String rawOtp) {
        String email = rawEmail.trim();
        userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with email " + email));

        PasswordResetOtp record = passwordResetOtpRepository
                .findTopByEmailIgnoreCaseAndUsedFalseOrderByCreatedAtDesc(email)
                .orElseThrow(() -> new RuntimeException("No active OTP found. Please request a new OTP."));

        if (record.getExpiresAt() != null && record.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired. Please request a new OTP.");
        }
        if (!record.getOtpCode().equals(rawOtp.trim())) {
            throw new RuntimeException("Invalid OTP. Please check the code sent to your email.");
        }
        return record;
    }

    private UserRequest toDto(User user) {
        UserRequest dto = new UserRequest();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setProfilePictureUrl(user.getProfilePictureUrl());
        return dto;
    }
}
