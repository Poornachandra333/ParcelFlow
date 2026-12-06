package com.parcelflow.pricing.config;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.parcelflow.pricing.dto.DeliverySpeed;
import com.parcelflow.pricing.dto.DeliveryZone;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "pricing")
public record PricingProperties(
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull @DecimalMin("0.00") BigDecimal baseCharge,
        @NotNull @DecimalMin("0.00") BigDecimal perKgCharge,
        @NotNull @DecimalMin("0.01") BigDecimal maxPackageWeightKg,
        @NotNull Map<String, @NotNull @DecimalMin("0.00") BigDecimal> zoneCharges,
        @NotNull Map<String, @NotNull @DecimalMin("0.00") BigDecimal> speedSurcharges) {

    public PricingProperties {
        zoneCharges = normalize(zoneCharges, DeliveryZone.values(), "zone");
        speedSurcharges = normalize(speedSurcharges, DeliverySpeed.values(), "speed");
    }

    private static Map<String, BigDecimal> normalize(
            Map<String, BigDecimal> configured,
            Enum<?>[] options,
            String category) {
        if (configured == null) {
            throw new IllegalArgumentException("Pricing configuration must define charges for every " + category);
        }
        Map<String, BigDecimal> normalized = new HashMap<>();
        configured.forEach((key, amount) -> {
            if (key == null || amount == null) {
                throw new IllegalArgumentException("Pricing configuration contains an invalid " + category);
            }
            String normalizedKey = key.toUpperCase(Locale.ROOT);
            if (normalized.containsKey(normalizedKey)) {
                throw new IllegalArgumentException("Pricing configuration contains a duplicate " + category);
            }
            normalized.put(normalizedKey, amount);
        });
        if (Arrays.stream(options).anyMatch(option -> !normalized.containsKey(option.name()))) {
            throw new IllegalArgumentException("Pricing configuration must define charges for every " + category);
        }
        return Map.copyOf(normalized);
    }
}
