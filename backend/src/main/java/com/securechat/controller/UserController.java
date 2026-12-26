package com.securechat.controller;

import com.securechat.dto.LoginRequest;
import com.securechat.dto.UserDTO;
import com.securechat.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for User authentication, listing, and status management.
 */
@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Person-name based login endpoint.
     * POST /api/users/login
     */
    @PostMapping("/login")
    public ResponseEntity<UserDTO> login(@RequestBody LoginRequest request) {
        UserDTO user = userService.loginUser(request.getUsername());
        return ResponseEntity.ok(user);
    }

    /**
     * Logout endpoint.
     * POST /api/users/logout/{userId}
     */
    @PostMapping("/logout/{userId}")
    public ResponseEntity<Void> logout(@PathVariable Long userId) {
        userService.logoutUser(userId);
        return ResponseEntity.ok().build();
    }

    /**
     * Get all users.
     * GET /api/users
     */
    @GetMapping
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    /**
     * Get all other users except current user.
     * GET /api/users/others/{currentUserId}
     */
    @GetMapping("/others/{currentUserId}")
    public ResponseEntity<List<UserDTO>> getOtherUsers(@PathVariable Long currentUserId) {
        return ResponseEntity.ok(userService.getOtherUsers(currentUserId));
    }
}
