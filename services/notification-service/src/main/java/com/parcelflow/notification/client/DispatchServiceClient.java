package com.parcelflow.notification.client;

import java.util.List;
import java.util.Set;

import com.parcelflow.notification.dto.PartnerAssignmentSummary;
import com.parcelflow.notification.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class DispatchServiceClient {

    private static final Set<String> ACTIVE_DISPATCH_STATUSES = Set.of("ASSIGNED", "ACCEPTED");
    private static final ParameterizedTypeReference<List<PartnerAssignmentSummary>> ASSIGNMENTS_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public DispatchServiceClient(@Qualifier("dispatchRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PartnerAssignmentSummary getCurrentAssignment(long shipmentId, String token) {
        try {
            List<PartnerAssignmentSummary> assignments = restClient.get()
                    .uri("/api/partner/assignments")
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(ASSIGNMENTS_TYPE);
            return assignments == null ? null : assignments.stream()
                    .filter(item -> item.shipmentId() == shipmentId)
                    .filter(item -> ACTIVE_DISPATCH_STATUSES.contains(item.dispatchStatus()))
                    .filter(item -> "ASSIGNED".equals(item.assignmentStatus())
                            || "ACCEPTED".equals(item.assignmentStatus()))
                    .findFirst()
                    .orElse(null);
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Dispatch service request failed", exception);
        }
    }
}
