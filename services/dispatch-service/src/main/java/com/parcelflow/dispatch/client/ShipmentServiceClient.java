package com.parcelflow.dispatch.client;

import com.parcelflow.dispatch.dto.ShipmentDetailsResponse;
import com.parcelflow.dispatch.exception.DispatchShipmentNotFoundException;
import com.parcelflow.dispatch.exception.DownstreamServiceException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ShipmentServiceClient {

    private final RestClient restClient;

    public ShipmentServiceClient(RestClient shipmentServiceRestClient) {
        this.restClient = shipmentServiceRestClient;
    }

    public ShipmentDetailsResponse getShipment(long shipmentId, String accessToken) {
        try {
            return restClient.get()
                    .uri("/api/admin/shipments/{id}", shipmentId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(ShipmentDetailsResponse.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new DispatchShipmentNotFoundException();
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Shipment Service could not verify the shipment");
        }
    }
}
