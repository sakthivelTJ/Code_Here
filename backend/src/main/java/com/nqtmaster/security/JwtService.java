package com.nqtmaster.security;

import com.nqtmaster.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long accessExpirationMs;
    private final long refreshExpirationMs;

    public JwtService(AppProperties appProperties) {
        this.signingKey = deriveKey(appProperties.getJwt().getSecret());
        this.accessExpirationMs = appProperties.getJwt().getExpirationMs();
        this.refreshExpirationMs = appProperties.getJwt().getRefreshExpirationMs();
    }

    public String generateAccessToken(UserDetails userDetails, String role) {
        return buildToken(userDetails.getUsername(), Map.of("role", role, "type", "access"), accessExpirationMs);
    }

    public String generateRefreshToken(UserDetails userDetails) {
        return buildToken(userDetails.getUsername(), Map.of("type", "refresh"), refreshExpirationMs);
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractTokenType(String token) {
        Object type = parseClaims(token).get("type");
        return type != null ? type.toString() : "";
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            Claims claims = parseClaims(token);
            String username = claims.getSubject();
            Date expiration = claims.getExpiration();
            return username != null
                    && username.equalsIgnoreCase(userDetails.getUsername())
                    && expiration != null
                    && expiration.after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public long getAccessExpirationSeconds() {
        return accessExpirationMs / 1000L;
    }

    private String buildToken(String subject, Map<String, Object> claims, long ttlMs) {
        Instant now = Instant.now();
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMs)))
                .signWith(signingKey)
                .compact();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private static SecretKey deriveKey(String secret) {
        String effectiveSecret = (secret == null || secret.isBlank())
                ? "default-dev-secret-change-me-immediately"
                : secret;
        byte[] raw = effectiveSecret.getBytes(StandardCharsets.UTF_8);
        // Hash to a guaranteed 256-bit key if shorter than 32 bytes
        if (raw.length < 32) {
            try {
                raw = MessageDigest.getInstance("SHA-256").digest(raw);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 unavailable", e);
            }
        }
        return Keys.hmacShaKeyFor(raw);
    }
}
