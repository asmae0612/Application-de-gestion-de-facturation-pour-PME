package com.pme.security;

import com.pme.domain.Utilisateur;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtUtil {

    private final SecretKey key = Keys.hmacShaKeyFor(
            System.getenv().getOrDefault("JWT_SECRET", "dev-secret-a-changer-en-production-0123456789")
                    .getBytes(StandardCharsets.UTF_8));

    // Crée un token valable 8 heures
    public String generate(Utilisateur u) {
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim("role", u.getRole())
                .expiration(new Date(System.currentTimeMillis() + 8 * 3600 * 1000))
                .signWith(key)
                .compact();
    }

    // Lit un token (lève une exception s'il est faux ou expiré)
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}