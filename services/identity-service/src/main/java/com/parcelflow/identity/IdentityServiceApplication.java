package com.parcelflow.identity;

import java.nio.charset.StandardCharsets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class IdentityServiceApplication {

    public static void main(String[] args) {
        requireEnvironmentVariable("IDENTITY_DB_USERNAME");
        requireEnvironmentVariable("IDENTITY_DB_PASSWORD");
        String jwtSecret = requireEnvironmentVariable("IDENTITY_JWT_SECRET");
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("IDENTITY_JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
        SpringApplication.run(IdentityServiceApplication.class, args);
    }

    private static String requireEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required");
        }
        return value;
    }
}
