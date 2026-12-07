package com.pme.security;

import com.pme.exception.AppException;
import io.javalin.http.Context;
import io.javalin.http.HandlerType;
import io.jsonwebtoken.Claims;

public class AccessManager {

    private final JwtUtil jwt;

    public AccessManager(JwtUtil jwt) {
        this.jwt = jwt;
    }

    // Appelé avant chaque requête /api/*
    public void check(Context ctx) {
        String path = ctx.path();
        if (ctx.method() == HandlerType.OPTIONS) return;
        if (path.equals("/api/health") || path.equals("/api/auth/login")) return;

        String header = ctx.header("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new AppException(401, "Token manquant");
        }

        Claims claims;
        try {
            claims = jwt.parse(header.substring(7));
        } catch (Exception e) {
            throw new AppException(401, "Token invalide ou expire");
        }

        String role = claims.get("role", String.class);
        ctx.attribute("userId", Integer.valueOf(claims.getSubject()));
        ctx.attribute("role", role);

        // Règles par rôle
        boolean ecriture = ctx.method() != HandlerType.GET;
        if (path.startsWith("/api/clients") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/audit") && !"ADMIN".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/stock") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/devis") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/produits") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/services") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/categories") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/commandes") && ecriture
                && !"ADMIN".equals(role) && !"RESPONSABLE_COMMERCIAL".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        // Factures et lignes de facture : création, validation, modification
        if (path.startsWith("/api/factures") && ecriture
                && !"ADMIN".equals(role) && !"AGENT_FACTURATION".equals(role)
                && !"GESTIONNAIRE_FINANCIER".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
        if (path.startsWith("/api/utilisateurs") && !"ADMIN".equals(role)) {
            throw new AppException(403, "Acces refuse");
        }
    }
}