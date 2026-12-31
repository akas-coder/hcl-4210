package com.akash.splitify.core_service.controller;
import com.akash.splitify.core_service.dto.UserRequest;
import com.akash.splitify.core_service.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
@RestController
@RequestMapping("/api/users")
public class UserController {
    @Autowired
    private UserService userService;
    @PostMapping
    public UserRequest createUser(@Valid @RequestBody UserRequest request) {
        return userService.createUser(request);
    }
    @GetMapping("/{id}")
    public UserRequest getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }
    @GetMapping
    public List<UserRequest> getAllUsers() {
        return userService.getAllUsers();
    }
    @GetMapping("/search")
    public List<UserRequest> searchUsers(@org.springframework.web.bind.annotation.RequestParam(value = "query", required = false) String query) {
        return userService.searchUsers(query);
    }
    @PutMapping("/{id}")
    public UserRequest updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        if (currentUserId == null || !currentUserId.equals(id)) {
            throw new SecurityException("You can only update your own profile");
        }
        return userService.updateUser(id, request);
    }
    @DeleteMapping("/{id}")
    public String deleteUser(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        if (currentUserId == null || !currentUserId.equals(id)) {
            throw new SecurityException("You can only delete your own account");
        }
        userService.deleteUser(id);
        return "User deleted";
    }
}