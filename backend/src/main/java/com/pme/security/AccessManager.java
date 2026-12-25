package com.pme.security;

import com.pme.exception.AppException;
import io.javalin.http.Context;
import io.javalin.http.HandlerType;
import io.jsonwebtoken.Claims;

import java.util.Set;

public class AccessManager {

    private static final Set<String> ROLES_CONNUS = Set.of(
            "ADMIN",
            "RESPONSABLE_COMMERCIAL",
            "AGENT_FACTURATION",
            "GESTIONNAIRE_FINANCIER"
    );

    private final JwtUtil jwt;

    public AccessManager(JwtUtil jwt) {
        this.jwt = jwt;
    }

    public void check(Context ctx) {
        String path = ctx.path();
        if (ctx.method() == HandlerType.OPTIONS) return;
        if (path.equals("/api/health") || path.equals("/api/auth/login")) return;

        String header = ctx.header("Authorization");
        if (header == null) {
            throw new AppException(401, "Token manquant");
        }
        String trimmed = header.trim();
        if (trimmed.length() <= 7 || !trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new AppException(401, "Token manquant");
        }

        Claims claims;
        try {
            claims = jwt.parse(trimmed.substring(7).trim());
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
        if (role == null || !ROLES_CONNUS.contains(role)) {
            throw new AppException(401, "Role token invalide");
        }
        ctx.attribute("role", role);

        boolean ecriture = switch (ctx.method()) {
            case POST, PUT, PATCH, DELETE -> true;
            default -> false;
        };

        boolean admin = "ADMIN".equals(role);
        boolean commercial = "RESPONSABLE_COMMERCIAL".equals(role);
        boolean agent = "AGENT_FACTURATION".equals(role);
        boolean financier = "GESTIONNAIRE_FINANCIER".equals(role);

        if ((path.startsWith("/api/audit") || path.startsWith("/api/utilisateurs")) && !admin) {
            throw new AppException(403, "Acces refuse");
        }

        if (path.startsWith("/api/rapports") && !admin && !financier && !commercial && !agent) {
            throw new AppException(403, "Acces refuse");
        }

        if (ecriture && (path.startsWith("/api/clients")
                || path.startsWith("/api/adresses-clients")
                || path.startsWith("/api/contacts-clients")
                || path.startsWith("/api/stock")
                || path.startsWith("/api/devis")
                || path.startsWith("/api/devis-envois")
                || path.startsWith("/api/produits")
                || path.startsWith("/api/services")
                || path.startsWith("/api/categories")
                || path.startsWith("/api/commandes")
                || path.startsWith("/api/livraisons")
                || path.startsWith("/api/prestations"))
                && !admin && !commercial) {
            throw new AppException(403, "Acces refuse");
        }

        if (ecriture && (path.startsWith("/api/fournisseurs") || path.startsWith("/api/depenses"))
                && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        if (ecriture && path.equals("/api/factures/synchroniser-retards")
                && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        if (ecriture && (path.startsWith("/api/factures") || path.startsWith("/api/facture-envois"))
                && !admin && !agent && !financier) {
            throw new AppException(403, "Acces refuse");
        }

        if (ecriture && (path.startsWith("/api/avoirs")
                || path.startsWith("/api/litiges")
                || path.startsWith("/api/relances")
                || path.startsWith("/api/paiements"))
                && !admin && !financier) {
            throw new AppException(403, "Acces refuse");
        }
    }
}