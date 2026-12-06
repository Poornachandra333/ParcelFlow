package com.parcelflow.dispatch.config;

import java.net.http.HttpClient;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class ServiceClientConfiguration {

    @Bean
    RestClient identityServiceRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return createClient(builder, properties.identityServiceUrl(), properties);
    }

    @Bean
    RestClient shipmentServiceRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        return createClient(builder, properties.shipmentServiceUrl(), properties);
    }

    private static RestClient createClient(
            RestClient.Builder builder,
            String baseUrl,
            IntegrationProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        return builder.clone().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }
}
