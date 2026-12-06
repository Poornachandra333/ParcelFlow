package com.parcelflow.tracking.client;

import java.util.List;

import com.parcelflow.tracking.dto.PartnerAssignmentResponse;
import com.parcelflow.tracking.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class DispatchServiceClient {

    private static final ParameterizedTypeReference<List<PartnerAssignmentResponse>> ASSIGNMENTS_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public DispatchServiceClient(@Qualifier("dispatchRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<PartnerAssignmentResponse> getPartnerAssignments(String token) {
        try {
            List<PartnerAssignmentResponse> assignments = restClient.get()
                    .uri("/api/partner/assignments")
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(ASSIGNMENTS_TYPE);
            return assignments == null ? List.of() : assignments;
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Dispatch service request failed", exception);
        }
    }
}
