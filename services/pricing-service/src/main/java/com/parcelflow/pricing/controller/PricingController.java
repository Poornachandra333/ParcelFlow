package com.parcelflow.pricing.controller;

import com.parcelflow.pricing.dto.PricingQuoteRequest;
import com.parcelflow.pricing.dto.PricingQuoteResponse;
import com.parcelflow.pricing.service.PricingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @PostMapping("/quote")
    public PricingQuoteResponse quote(@Valid @RequestBody PricingQuoteRequest request) {
        return pricingService.quote(request);
    }
}
