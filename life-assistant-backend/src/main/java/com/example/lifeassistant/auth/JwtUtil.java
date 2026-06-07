package com.example.lifeassistant.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final long expireSeconds;

    public JwtUtil(
            @Value("${app.security.jwt-secret}") String secret,
            @Value("${app.security.jwt-expire-seconds}") long expireSeconds
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
    }

    public TokenInfo generateToken(Long userId, String username) {
        Date now = new Date();
        Date expireAt = new Date(now.getTime() + Duration.ofSeconds(expireSeconds).toMillis());
        String tokenId = UUID.randomUUID().toString();
        String token = Jwts.builder()
                .id(tokenId)
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(expireAt)
                .signWith(secretKey)
                .compact();
        return new TokenInfo(token, tokenId, expireAt.getTime(), expireSeconds);
    }

    public LoginUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new LoginUser(
                Long.valueOf(claims.getSubject()),
                claims.get("username", String.class),
                claims.getId()
        );
    }

    @Data
    public static class TokenInfo {
        private final String token;
        private final String tokenId;
        private final Long expireAt;
        private final Long expireSeconds;
    }
}
