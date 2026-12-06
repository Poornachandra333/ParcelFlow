package com.parcelflow.accountability.client;

import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.parcelflow.accountability.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class DispatchServiceClient {

    private static final Set<String> ACTIVE_ASSIGNMENT_STATUSES = Set.of("ASSIGNED", "ACCEPTED");
    private static final Set<String> ACTIVE_DISPATCH_STATUSES = Set.of("ASSIGNED", "ACCEPTED");
    private static final ParameterizedTypeReference<List<PartnerAssignment>> ASSIGNMENTS_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public DispatchServiceClient(@Qualifier("dispatchRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public boolean isCurrentPartnerAssigned(long shipmentId, String token) {
        try {
            List<PartnerAssignment> assignments = restClient.get()
                    .uri("/api/partner/assignments")
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(ASSIGNMENTS_TYPE);
            return assignments != null && assignments.stream()
                    .anyMatch(assignment -> assignment.shipmentId() == shipmentId
                            && ACTIVE_ASSIGNMENT_STATUSES.contains(assignment.assignmentStatus())
                            && ACTIVE_DISPATCH_STATUSES.contains(assignment.dispatchStatus()));
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Dispatch service request failed", exception);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PartnerAssignment(long shipmentId, String assignmentStatus, String dispatchStatus) {
    }
}
