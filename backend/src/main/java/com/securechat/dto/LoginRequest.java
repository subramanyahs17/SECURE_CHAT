package com.securechat.dto;

/**
 * Data Transfer Object for user name login request.
 */
public class LoginRequest {

    private String username;

    public LoginRequest() {
    }

    public LoginRequest(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
