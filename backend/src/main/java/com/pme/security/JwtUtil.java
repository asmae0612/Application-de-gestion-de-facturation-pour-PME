package com.pme.security;

import com.pme.domain.Utilisateur;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtUtil {

    private static final long DUREE_MS = 8L * 3600L * 1000L;
    private static final String DEV_SECRET = "dev-secret-a-changer-en-production-0123456789";

    private final SecretKey key;

    public JwtUtil() {
        String envSecret = System.getenv("JWT_SECRET");
        String secret = (envSecret != null && !envSecret.isBlank()) ? envSecret : DEV_SECRET;
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 octets");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // Crée un token valable 8 heures
    public String generate(Utilisateur u) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim("role", u.getRole())
                .issuedAt(new Date(now))
                .expiration(new Date(now + DUREE_MS))
                .signWith(key)
                .compact();
    }

    // Lit un token (lève une exception s'il est faux ou expiré)
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}