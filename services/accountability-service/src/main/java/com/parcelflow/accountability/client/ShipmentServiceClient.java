package com.parcelflow.accountability.client;

import com.parcelflow.accountability.dto.ShipmentSnapshot;
import com.parcelflow.accountability.exception.AccountabilityNotFoundException;
import com.parcelflow.accountability.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ShipmentServiceClient {

    private final RestClient restClient;

    public ShipmentServiceClient(@Qualifier("shipmentRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public ShipmentSnapshot getCustomerShipment(long shipmentId, String token) {
        try {
            return restClient.get()
                    .uri("/api/shipments/{shipmentId}", shipmentId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(ShipmentSnapshot.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new AccountabilityNotFoundException("Shipment was not found");
        } catch (HttpClientErrorException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Shipment service request failed", exception);
        }
    }
}
