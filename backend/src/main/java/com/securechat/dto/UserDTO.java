package com.securechat.dto;

import com.securechat.entity.User;
import java.time.LocalDateTime;

/**
 * Data Transfer Object representing User information sent to/from API endpoints.
 */
public class UserDTO {

    private Long id;
    private String username;
    private User.UserStatus status;
    private LocalDateTime lastSeen;

    public UserDTO() {
    }

    public UserDTO(Long id, String username, User.UserStatus status, LocalDateTime lastSeen) {
        this.id = id;
        this.username = username;
        this.status = status;
        this.lastSeen = lastSeen;
    }

    public static UserDTO fromEntity(User user) {
        if (user == null) return null;
        return new UserDTO(
                user.getId(),
                user.getUsername(),
                user.getStatus(),
                user.getLastSeen()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public User.UserStatus getStatus() {
        return status;
    }

    public void setStatus(User.UserStatus status) {
        this.status = status;
    }

    public LocalDateTime getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(LocalDateTime lastSeen) {
        this.lastSeen = lastSeen;
    }
}
