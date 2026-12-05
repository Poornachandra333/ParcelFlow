package com.parcelflow.identity.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "identity.jwt")
public record JwtProperties(String secret, String issuer, Duration accessTokenTtl) {
}
