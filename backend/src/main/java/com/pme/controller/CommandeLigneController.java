package com.pme.controller;

import com.pme.domain.CommandeLigne;
import com.pme.service.CommandeLigneService;
import io.javalin.Javalin;

public class CommandeLigneController {

    private final CommandeLigneService service;

    public CommandeLigneController(CommandeLigneService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/commandes/{id}/lignes", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findByCommande(id));
        });

        // Body : {"produitId":1,"quantiteCommandee":5}  (prix, TVA et désignation viennent du produit)
        app.post("/api/commandes/{id}/lignes", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            CommandeLigne body = ctx.bodyAsClass(CommandeLigne.class);
            ctx.status(201).json(service.ajouter(id, body, extractUserId(ctx)));
        });

        app.put("/api/commandes/{id}/lignes/{ligneId}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            int ligneId = Integer.parseInt(ctx.pathParam("ligneId"));
            CommandeLigne body = ctx.bodyAsClass(CommandeLigne.class);
            ctx.json(service.modifier(id, ligneId, body, extractUserId(ctx)));
        });

        app.delete("/api/commandes/{id}/lignes/{ligneId}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            int ligneId = Integer.parseInt(ctx.pathParam("ligneId"));
            ctx.json(service.supprimer(id, ligneId, extractUserId(ctx)));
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