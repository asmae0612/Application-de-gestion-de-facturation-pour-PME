package com.pme.controller;

import com.pme.service.FactureService;
import io.javalin.Javalin;

import java.util.Map;

public class FactureController {

    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/factures/creances", ctx -> ctx.json(service.creances()));

        app.post("/api/factures/synchroniser-retards", ctx ->
                ctx.json(Map.of("misesAJour", service.synchroniserRetards())));

        app.get("/api/factures", ctx -> {
            String statut = ctx.queryParam("statut");
            String clientParam = ctx.queryParam("clientId");
            Integer clientId = (clientParam != null && !clientParam.isBlank())
                    ? Integer.parseInt(clientParam) : null;
            ctx.json(service.findAll(statut, clientId));
        });

        app.get("/api/factures/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findById(id));
        });

        app.post("/api/factures/depuis-commande/{commandeId}", ctx -> {
            int commandeId = Integer.parseInt(ctx.pathParam("commandeId"));
            String delaiParam = ctx.queryParam("delaiJours");
            int delai = (delaiParam != null && !delaiParam.isBlank())
                    ? Integer.parseInt(delaiParam) : 30;
            Integer userId = extractUserId(ctx);
            ctx.status(201).json(service.creerDepuisCommande(commandeId, delai, userId));
        });

        app.post("/api/factures/{id}/avoirs", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Object valeur = ctx.bodyAsClass(Map.class).get("montantHt");
            java.math.BigDecimal montantHt;
            try {
                montantHt = new java.math.BigDecimal(String.valueOf(valeur));
            } catch (NumberFormatException e) {
                throw new com.pme.exception.AppException(400, "Montant HT invalide");
            }
            ctx.status(201).json(service.creerAvoir(id, montantHt, extractUserId(ctx)));
        });

        app.post("/api/factures/{id}/valider", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Integer userId = extractUserId(ctx);
            ctx.json(service.valider(id, userId));
        });
    }

    private Integer extractUserId(io.javalin.http.Context ctx) {
        Object attr = ctx.attribute("userId");
        if (attr instanceof Integer i) {
            return i;
        }
        String header = ctx.header("X-User-Id");
        if (header != null && !header.isBlank()) {
            try {
                return Integer.parseInt(header);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}