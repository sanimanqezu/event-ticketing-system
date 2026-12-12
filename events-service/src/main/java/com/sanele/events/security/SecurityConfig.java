package com.sanele.events.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless, JWT-based security for events-service.
 *
 * <ul>
 *   <li>Public catalogue reads ({@code GET /api/events/**}) stay open.</li>
 *   <li>Event management ({@code POST/PUT/DELETE /api/events}) requires {@code ROLE_ADMIN}.</li>
 *   <li>Internal seat endpoints ({@code /reserve}, {@code /release}) require a valid token — they
 *       are called service-to-service by bookings-service, which forwards the caller's bearer token.</li>
 *   <li>Everything else requires authentication.</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // API docs + health probes
                        .requestMatchers(
                                "/swagger-ui.html", "/swagger-ui/**",
                                "/api-docs/**", "/v3/api-docs/**",
                                "/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        // Internal service-to-service seat operations — any valid token
                        .requestMatchers(HttpMethod.POST, "/api/events/*/reserve", "/api/events/*/release").authenticated()
                        // Admin-only event management
                        .requestMatchers(HttpMethod.POST, "/api/events").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/events/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/events/*").hasRole("ADMIN")
                        // Public catalogue reads (list, detail, availability)
                        .requestMatchers(HttpMethod.GET, "/api/events/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
