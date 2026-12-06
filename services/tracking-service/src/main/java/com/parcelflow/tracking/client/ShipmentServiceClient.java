package com.parcelflow.tracking.client;

import com.parcelflow.tracking.dto.ShipmentSnapshot;
import com.parcelflow.tracking.exception.DownstreamServiceException;
import com.parcelflow.tracking.exception.TrackingNotFoundException;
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
        return get("/api/shipments/" + shipmentId, token);
    }

    public ShipmentSnapshot getAdminShipment(long shipmentId, String token) {
        return get("/api/admin/shipments/" + shipmentId, token);
    }

    private ShipmentSnapshot get(String path, String token) {
        try {
            return restClient.get()
                    .uri(path)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(ShipmentSnapshot.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new TrackingNotFoundException("Shipment was not found");
        } catch (HttpClientErrorException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Shipment service request failed", exception);
        }
    }
}
