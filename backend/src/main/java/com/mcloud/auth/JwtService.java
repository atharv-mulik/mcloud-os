package com.mcloud.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long accessExpirySeconds;

    public JwtService(
            @Value("${mcloud.jwt.secret}") String secret,
            @Value("${mcloud.jwt.access-expiry-seconds:3600}") long accessExpirySeconds) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirySeconds = accessExpirySeconds;
    }

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessExpirySeconds)));

        if (user.getAccountId() != null) {
            builder.claim("accountId", user.getAccountId().toString());
        }
        if (user.getContactId() != null) {
            builder.claim("contactId", user.getContactId().toString());
        }
        return builder.signWith(signingKey).compact();
    }

    public AuthenticatedUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        String email = claims.get("email", String.class);
        Role role = Role.valueOf(claims.get("role", String.class));
        String accountStr = claims.get("accountId", String.class);
        String contactStr = claims.get("contactId", String.class);

        return new AuthenticatedUser(
                userId,
                accountStr != null ? UUID.fromString(accountStr) : null,
                contactStr != null ? UUID.fromString(contactStr) : null,
                email,
                role
        );
    }
}
