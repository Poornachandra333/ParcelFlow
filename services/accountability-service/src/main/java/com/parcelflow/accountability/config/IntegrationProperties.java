package com.parcelflow.accountability.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "integrations")
public record IntegrationProperties(
        String shipmentServiceUrl,
        String dispatchServiceUrl,
        Duration connectTimeout,
        Duration readTimeout,
        boolean allowInternalHttp) {
}
