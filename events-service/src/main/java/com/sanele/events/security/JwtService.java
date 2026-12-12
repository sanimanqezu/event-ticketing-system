package com.sanele.events.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;

/**
 * Validates and parses HS256-signed JWTs.
 *
 * <p>The signing secret is read from the {@code app.security.jwt.secret} property, which is bound
 * to the {@code JWT_SECRET} environment variable with <strong>no default</strong>. If it is missing
 * or shorter than 32 bytes the service fails to start — we never fall back to a hard-coded key.</p>
 *
 * <p>events-service only ever <em>validates</em> tokens; they are issued by bookings-service using
 * the same shared secret, so a token minted there is accepted here.</p>
 */
@Component
public class JwtService {

    private final String secret;
    private SecretKey key;

    public JwtService(@Value("${app.security.jwt.secret}") String secret) {
        this.secret = secret;
    }

    @PostConstruct
    void init() {
        if (!StringUtils.hasText(secret) || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret is missing or too short. Set the JWT_SECRET environment variable " +
                            "to a value of at least 32 characters.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Parses and verifies the signature/expiry of the given token, returning its claims. */
    public Claims parse(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Extracts granted-authority names from the {@code roles} claim (e.g. {@code ROLE_ADMIN}). */
    public List<String> extractRoles(Claims claims) {
        Object roles = claims.get("roles");
        if (roles instanceof Collection<?> collection) {
            return collection.stream().map(String::valueOf).toList();
        }
        return List.of();
    }
}
