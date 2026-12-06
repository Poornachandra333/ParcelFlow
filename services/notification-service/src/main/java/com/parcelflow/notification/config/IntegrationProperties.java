package com.parcelflow.notification.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "integrations")
public record IntegrationProperties(
        String identityServiceUrl,
        String dispatchServiceUrl,
        String trackingServiceUrl,
        Duration connectTimeout,
        Duration readTimeout,
        boolean allowInternalHttp) {
}
