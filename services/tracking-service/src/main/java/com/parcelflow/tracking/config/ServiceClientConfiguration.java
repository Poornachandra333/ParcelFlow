package com.parcelflow.tracking.config;

import java.net.http.HttpClient;
import java.net.URI;
import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ServiceClientConfiguration {

    @Bean
    RestClient shipmentRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return client(builder, properties.shipmentServiceUrl(), properties);
    }

    @Bean
    RestClient dispatchRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return client(builder, properties.dispatchServiceUrl(), properties);
    }

    @Bean
    RestClient accountabilityRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return client(builder, properties.accountabilityServiceUrl(), properties);
    }

    private static RestClient client(
            RestClient.Builder builder,
            String baseUrl,
            IntegrationProperties properties) {
        URI uri = URI.create(baseUrl);
        boolean loopback = Set.of("localhost", "127.0.0.1", "::1").contains(uri.getHost());
        if (!"https".equalsIgnoreCase(uri.getScheme())
                && !(loopback && "http".equalsIgnoreCase(uri.getScheme()))
                && !(properties.allowInternalHttp() && "http".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalStateException("Non-loopback service integration URLs must use HTTPS");
        }
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return builder.clone().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }
}
