package com.parcelflow.pricing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.parcelflow.pricing.config.PricingProperties;
import com.parcelflow.pricing.dto.DeliverySpeed;
import com.parcelflow.pricing.dto.DeliveryZone;
import com.parcelflow.pricing.dto.PricingQuoteRequest;
import com.parcelflow.pricing.dto.PricingQuoteResponse;
import com.parcelflow.pricing.exception.InvalidPricingRequestException;
import org.springframework.stereotype.Service;

@Service
public class PricingService {

    private static final int CURRENCY_SCALE = 2;

    private final PricingProperties properties;

    public PricingService(PricingProperties properties) {
        this.properties = properties;
    }

    public PricingQuoteResponse quote(PricingQuoteRequest request) {
        BigDecimal weight = request.packageWeightKg();
        if (weight.compareTo(properties.maxPackageWeightKg()) > 0) {
            throw new InvalidPricingRequestException(
                    "Package weight must not exceed " + properties.maxPackageWeightKg() + " kg");
        }
        BigDecimal weightCharge = weight.multiply(properties.perKgCharge()).setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        BigDecimal baseCharge = money(properties.baseCharge());
        BigDecimal distanceCharge = money(configuredCharge(properties.zoneCharges(), request.deliveryZone()));
        BigDecimal speedSurcharge = money(configuredCharge(properties.speedSurcharges(), request.deliverySpeed()));
        BigDecimal total = baseCharge.add(weightCharge).add(distanceCharge).add(speedSurcharge);
        return new PricingQuoteResponse(
                properties.currency(),
                weight,
                request.deliveryZone(),
                request.deliverySpeed(),
                baseCharge,
                weightCharge,
                distanceCharge,
                speedSurcharge,
                total);
    }

    private static BigDecimal configuredCharge(java.util.Map<String, BigDecimal> charges, Enum<?> option) {
        BigDecimal amount = charges.get(option.name());
        if (amount == null) {
            throw new IllegalStateException("Pricing configuration is missing a charge for " + option.name());
        }
        return amount;
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
    }
}
