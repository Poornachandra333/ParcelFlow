package com.parcelflow.dispatch.client;

import com.parcelflow.dispatch.dto.IdentityUserResponse;
import com.parcelflow.dispatch.exception.DownstreamServiceException;
import com.parcelflow.dispatch.exception.IdentityUserNotFoundException;
import com.parcelflow.dispatch.exception.InvalidDeliveryPartnerException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class IdentityServiceClient {

    private final RestClient restClient;

    public IdentityServiceClient(RestClient identityServiceRestClient) {
        this.restClient = identityServiceRestClient;
    }

    public IdentityUserResponse getUser(long userId, String accessToken) {
        try {
            IdentityUserResponse response = restClient.get()
                    .uri("/api/admin/users/{id}", userId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(IdentityUserResponse.class);
            if (response == null) {
                throw new DownstreamServiceException("Identity Service returned an empty user response");
            }
            return response;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new IdentityUserNotFoundException();
        } catch (RestClientException exception) {
            throw new DownstreamServiceException("Identity Service could not complete the request");
        }
    }

    public IdentityUserResponse requireDeliveryPartner(long userId, String accessToken) {
        IdentityUserResponse identityUser = getUser(userId, accessToken);
        if (identityUser.id() != userId || !"DELIVERY_PARTNER".equals(identityUser.role())) {
            throw new InvalidDeliveryPartnerException(
                    "The identity account must have the DELIVERY_PARTNER role");
        }
        return identityUser;
    }
}
