package com.securechat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Secure Chat Spring Boot application.
 * Starts the embedded Tomcat server, initializes Spring Context,
 * and sets up JPA repositories and WebSocket endpoints.
 */
@SpringBootApplication
public class SecureChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecureChatApplication.class, args);
    }
}
