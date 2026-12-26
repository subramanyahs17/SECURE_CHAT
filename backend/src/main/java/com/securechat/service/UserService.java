package com.securechat.service;

import com.securechat.dto.UserDTO;
import com.securechat.entity.User;
import com.securechat.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service managing User registration, name-based login, and status updates.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Person-name based login logic.
     * Finds existing user or creates a new user, updating status to ONLINE.
     */
    @Transactional
    public UserDTO loginUser(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }

        String cleanedUsername = username.trim();

        User user = userRepository.findByUsername(cleanedUsername)
                .map(existingUser -> {
                    existingUser.setStatus(User.UserStatus.ONLINE);
                    existingUser.setLastSeen(LocalDateTime.now());
                    return userRepository.save(existingUser);
                })
                .orElseGet(() -> {
                    User newUser = new User(cleanedUsername);
                    newUser.setStatus(User.UserStatus.ONLINE);
                    return userRepository.save(newUser);
                });

        return UserDTO.fromEntity(user);
    }

    /**
     * Logout user by setting status to OFFLINE and recording last seen time.
     */
    @Transactional
    public void logoutUser(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setStatus(User.UserStatus.OFFLINE);
            user.setLastSeen(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    /**
     * Update status by username (used when WebSockets disconnect).
     */
    @Transactional
    public void updateUserStatus(String username, User.UserStatus status) {
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setStatus(status);
            user.setLastSeen(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    /**
     * Retrieve all registered users.
     */
    @Transactional(readOnly = true)
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Retrieve all other users except the currently logged in user.
     */
    @Transactional(readOnly = true)
    public List<UserDTO> getOtherUsers(Long currentUserId) {
        return userRepository.findAll().stream()
                .filter(user -> !user.getId().equals(currentUserId))
                .map(UserDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get user by ID.
     */
    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long userId) {
        return userRepository.findById(userId);
    }

    /**
     * Get user by username.
     */
    @Transactional(readOnly = true)
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
}
