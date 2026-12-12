package com.sanele.bookings.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Propagates the caller's {@code Authorization} header on outbound Feign calls to events-service.
 *
 * <p>The internal {@code /reserve} and {@code /release} endpoints on events-service require a valid
 * token. Because booking creation and cancellation are themselves authenticated, we simply forward
 * the incoming bearer token so the downstream call is authenticated as the same user.</p>
 */
@Configuration
public class FeignClientConfig {

    @Bean
    public RequestInterceptor bearerTokenForwardingInterceptor() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String authorization = attributes.getRequest().getHeader("Authorization");
                if (authorization != null && !authorization.isBlank()) {
                    template.header("Authorization", authorization);
                }
            }
        };
    }
}
