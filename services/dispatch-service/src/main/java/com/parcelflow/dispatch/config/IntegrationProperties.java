package com.parcelflow.dispatch.config;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "integrations")
public record IntegrationProperties(
        String identityServiceUrl,
        String shipmentServiceUrl,
        Duration connectTimeout,
        Duration readTimeout,
        boolean allowInternalHttp) {

    public IntegrationProperties {
        validateBaseUrl(identityServiceUrl, "IDENTITY_SERVICE_URL", allowInternalHttp);
        validateBaseUrl(shipmentServiceUrl, "SHIPMENT_SERVICE_URL", allowInternalHttp);
        validateTimeout(connectTimeout, "SERVICE_CLIENT_CONNECT_TIMEOUT");
        validateTimeout(readTimeout, "SERVICE_CLIENT_READ_TIMEOUT");
    }

    private static void validateBaseUrl(String value, String propertyName, boolean allowInternalHttp) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(propertyName + " must be a valid service base URL");
        }
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(propertyName + " must be a valid service base URL");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost() == null ? "" : uri.getHost().replace("[", "").replace("]", "")
                .toLowerCase(Locale.ROOT);
        boolean localHttp = "http".equals(scheme)
                && ("localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host));
        boolean explicitlyAllowedInternalHttp = allowInternalHttp && "http".equals(scheme);
        if (uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getQuery() != null
                || uri.getFragment() != null
                || !("https".equals(scheme) || localHttp || explicitlyAllowedInternalHttp)) {
            throw new IllegalArgumentException(
                    propertyName + " must use HTTPS except for loopback or explicitly enabled internal HTTP");
        }
    }

    private static void validateTimeout(Duration timeout, String propertyName) {
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException(propertyName + " must be a positive duration");
        }
    }
}
