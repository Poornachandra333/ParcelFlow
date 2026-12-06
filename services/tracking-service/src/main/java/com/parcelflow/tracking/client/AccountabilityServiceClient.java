package com.parcelflow.tracking.client;

import com.parcelflow.tracking.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AccountabilityServiceClient {

    private final RestClient restClient;

    public AccountabilityServiceClient(@Qualifier("accountabilityRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public boolean isDeliveryOtpVerified(long shipmentId, String token) {
        try {
            VerificationResponse response = restClient.get()
                    .uri("/api/accountability/shipments/{shipmentId}/delivery-otp/verified", shipmentId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(VerificationResponse.class);
            return response != null && response.verified();
        } catch (HttpClientErrorException.NotFound exception) {
            return false;
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Accountability service request failed", exception);
        }
    }

    private record VerificationResponse(boolean verified) {
    }
}
