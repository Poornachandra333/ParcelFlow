package com.parcelflow.accountability.config;

import com.parcelflow.accountability.security.ApiAccessDeniedHandler;
import com.parcelflow.accountability.security.ApiAuthenticationEntryPoint;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableConfigurationProperties(IntegrationProperties.class)
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            ApiAuthenticationEntryPoint authenticationEntryPoint,
            ApiAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/accountability/shipments/*/delivery-otp")
                        .hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/accountability/shipments/*/delivery-otp/verify")
                        .hasRole("DELIVERY_PARTNER")
                        .requestMatchers(HttpMethod.GET, "/api/accountability/shipments/*/delivery-otp/verified")
                        .hasRole("DELIVERY_PARTNER")
                        .requestMatchers(HttpMethod.POST, "/api/accountability/shipments/*/proof")
                        .hasRole("DELIVERY_PARTNER")
                        .requestMatchers(HttpMethod.POST, "/api/accountability/shipments/*/disputes")
                        .hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/accountability/shipments/*/disputes")
                        .hasRole("CUSTOMER")
                        .requestMatchers("/api/accountability/disputes/mine").hasRole("CUSTOMER")
                        .requestMatchers("/api/accountability/disputes/**").hasRole("ADMIN")
                        .requestMatchers("/api/accountability/shipments/**").hasAnyRole(
                                "CUSTOMER", "ADMIN", "DELIVERY_PARTNER")
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }
}
