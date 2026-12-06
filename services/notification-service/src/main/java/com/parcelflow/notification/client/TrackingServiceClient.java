package com.parcelflow.notification.client;

import java.util.List;

import com.parcelflow.notification.dto.TrackingEventSummary;
import com.parcelflow.notification.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TrackingServiceClient {

    private static final ParameterizedTypeReference<List<TrackingEventSummary>> EVENTS_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public TrackingServiceClient(@Qualifier("trackingRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<TrackingEventSummary> getTimeline(long shipmentId, String token) {
        try {
            List<TrackingEventSummary> events = restClient.get()
                    .uri("/api/tracking/shipments/{shipmentId}", shipmentId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(EVENTS_TYPE);
            return events == null ? List.of() : events;
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Tracking service request failed", exception);
        }
    }
}
