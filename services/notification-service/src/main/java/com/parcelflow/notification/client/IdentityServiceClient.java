package com.parcelflow.notification.client;

import com.parcelflow.notification.dto.IdentityUserSummaryResponse;
import com.parcelflow.notification.exception.NotificationNotFoundException;
import com.parcelflow.notification.exception.DownstreamServiceException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class IdentityServiceClient {

    private final RestClient restClient;

    public IdentityServiceClient(RestClient identityRestClient) {
        this.restClient = identityRestClient;
    }

    public IdentityUserSummaryResponse getUser(long userId, String token) {
        try {
            return restClient.get()
                    .uri("/api/admin/users/{id}", userId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(IdentityUserSummaryResponse.class);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new NotificationNotFoundException("Notification recipient was not found");
        } catch (HttpClientErrorException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Identity service request failed", exception);
        }
    }
}
