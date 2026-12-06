package com.parcelflow.notification.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.util.Set;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(IntegrationProperties.class)
public class ServiceClientConfiguration {

    @Bean
    RestClient identityRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return client(builder, properties.identityServiceUrl(), properties);
    }

    @Bean
    RestClient dispatchRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return client(builder, properties.dispatchServiceUrl(), properties);
    }

    @Bean
    RestClient trackingRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return client(builder, properties.trackingServiceUrl(), properties);
    }

    private static RestClient client(
            RestClient.Builder builder,
            String baseUrl,
            IntegrationProperties properties) {
        URI uri = URI.create(baseUrl);
        boolean loopback = uri.getHost() != null
                && Set.of("localhost", "127.0.0.1", "::1").contains(uri.getHost());
        if (!"https".equalsIgnoreCase(uri.getScheme())
                && !(loopback && "http".equalsIgnoreCase(uri.getScheme()))
                && !(properties.allowInternalHttp() && "http".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalStateException("Non-loopback service integration URLs must use HTTPS");
        }
        if (uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalStateException("Service integration URLs cannot include credentials or query data");
        }
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
