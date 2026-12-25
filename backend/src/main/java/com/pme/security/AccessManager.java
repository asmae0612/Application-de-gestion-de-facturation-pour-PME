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

        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new AppException(401, "Subject token invalide");
        }

        try {
            ctx.attribute("userId", Integer.valueOf(subject));
        } catch (NumberFormatException e) {
            throw new AppException(401, "Subject token invalide");
        }

        String role = claims.get("role", String.class);
        ctx.attribute("role", role);

        ctx.attribute("userId", Integer.valueOf(claims.getSubject()));
        ctx.attribute("role", role);

        // Règles par rôle
        boolean ecriture = ctx.method() != HandlerType.GET;
        boolean admin = "ADMIN".equals(role);
        boolean commercial = "RESPONSABLE_COMMERCIAL".equals(role);
        boolean agent = "AGENT_FACTURATION".equals(role);
        boolean financier = "GESTIONNAIRE_FINANCIER".equals(role);

        // Clients, stock, devis, produits, commandes (et livraisons) : écriture admin + commercial
        if (ecriture && (path.startsWith("/api/clients")
                || path.startsWith("/api/stock")
                || path.startsWith("/api/devis")
                || path.startsWith("/api/produits")
                || path.startsWith("/api/services")
                || path.startsWith("/api/categories")
                || path.startsWith("/api/commandes")
                || path.startsWith("/api/prestations"))
                || path.startsWith("/api/commandes"))
                && !admin && !commercial) {
            throw new AppException(403, "Acces refuse");
        }

        // Fournisseurs et dépenses : écriture réservée au gestionnaire financier et à l'admin
        if (ecriture && (path.startsWith("/api/fournisseurs") || path.startsWith("/api/depenses"))
                && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        // Rapports financiers : admin, financier et commercial
        if (path.startsWith("/api/rapports") && !admin && !financier && !commercial) {
            throw new AppException(403, "Acces refuse");
        }

        // Audit : admin seulement (même en lecture)
        if (path.startsWith("/api/audit") && !admin) {
            throw new AppException(403, "Acces refuse");
        }

        // Utilisateurs : admin seulement
        if (path.startsWith("/api/utilisateurs") && !admin) {
            throw new AppException(403, "Acces refuse");
        }

        // Factures : création, validation, modification
        if (ecriture && path.startsWith("/api/factures") && !admin && !agent && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        if (ecriture && path.startsWith("/api/litiges") && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        // Relances : écriture réservée au gestionnaire financier et à l'admin
        if (ecriture && path.startsWith("/api/relances") && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        // Paiements : écriture réservée au gestionnaire financier et à l'admin
        if (ecriture && path.startsWith("/api/paiements") && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }
        // Litiges : ouverture, changement d'état, pièces
        if (ecriture && path.startsWith("/api/litiges") && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }
        if (ecriture && path.startsWith("/api/relances") && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }
    }
}