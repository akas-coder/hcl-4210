package com.akash.splitify.user_service.service;

import com.akash.splitify.user_service.dto.UserRequest;
import com.akash.splitify.user_service.entity.User;
import com.akash.splitify.user_service.exception.ResourceNotFoundException;
import com.akash.splitify.user_service.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public UserRequest createUser(UserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());

        User saved = userRepository.save(user);
        return convertToDto(saved);
    }

    public UserRequest getUserById(Long id) {
        User user = findUser(id);
        return convertToDto(user);
    }

    public List<UserRequest> getAllUsers() {
        List<User> users = userRepository.findAll();
        List<UserRequest> result = new ArrayList<>();

        for (User user : users) {
            result.add(convertToDto(user));
        }
        return result;
    }

    public List<UserRequest> searchUsers(String query) {
        if (query == null || query.isBlank()) {
            return getAllUsers();
        }
        String trimmed = query.trim();
        List<User> users = userRepository.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(trimmed, trimmed);
        List<UserRequest> result = new ArrayList<>();
        for (User user : users) {
            result.add(convertToDto(user));
        }
        return result;
    }

    public UserRequest updateUser(Long id, UserRequest request) {
        User user = findUser(id);
        if (request.getEmail() != null && !request.getEmail().equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new RuntimeException("Email already registered");
            }
            user.setEmail(request.getEmail());
        }
        user.setName(request.getName());
        user.setPhone(request.getPhone());
        if (request.getProfilePictureUrl() != null) {
            user.setProfilePictureUrl(request.getProfilePictureUrl());
        }

        User saved = userRepository.save(user);
        return convertToDto(saved);
    }

    public void deleteUser(Long id) {
        User user = findUser(id);
        userRepository.delete(user);
    }

    private User findUser(Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            throw new ResourceNotFoundException("User not found with id " + id);
        }
        return user;
    }

    private UserRequest convertToDto(User user) {
        UserRequest dto = new UserRequest();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setProfilePictureUrl(user.getProfilePictureUrl());
        return dto;
    }
}