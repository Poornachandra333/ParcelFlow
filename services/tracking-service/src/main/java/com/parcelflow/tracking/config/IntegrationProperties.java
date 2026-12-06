package com.parcelflow.tracking.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "integrations")
public record IntegrationProperties(
        String shipmentServiceUrl,
        String dispatchServiceUrl,
        String accountabilityServiceUrl,
        Duration connectTimeout,
        Duration readTimeout,
        boolean allowInternalHttp) {
}
