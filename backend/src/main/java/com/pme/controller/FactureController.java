package com.pme.controller;

import com.pme.service.FactureService;
import io.javalin.Javalin;

public class FactureController {

    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // "creances" AVANT "{id}", sinon Javalin prendrait "creances" pour un id
        app.get("/api/factures/creances", ctx -> ctx.json(service.creances()));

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

        // Crée un brouillon depuis une commande livrée. Option : ?delaiJours=30
        app.post("/api/factures/depuis-commande/{commandeId}", ctx -> {
            int commandeId = Integer.parseInt(ctx.pathParam("commandeId"));
            String delaiParam = ctx.queryParam("delaiJours");
            int delai = (delaiParam != null && !delaiParam.isBlank())
                    ? Integer.parseInt(delaiParam) : 30;
            Integer userId = extractUserId(ctx);
            ctx.status(201).json(service.creerDepuisCommande(commandeId, delai, userId));
        });

        // Valide la facture : elle est alors verrouillée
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