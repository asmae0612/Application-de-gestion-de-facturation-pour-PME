package com.pme.controller;

import com.pme.domain.Commande;
import com.pme.service.CommandeService;
import io.javalin.Javalin;

import java.util.Map;

public class CommandeController {

    private final CommandeService service;

    public CommandeController(CommandeService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/commandes", ctx -> ctx.json(service.findAll()));

        app.get("/api/commandes/{id}", ctx ->
                ctx.json(service.findById(Integer.parseInt(ctx.pathParam("id")))));

        // Commande directe (sans devis)
        app.post("/api/commandes", ctx -> {
            Commande c = service.create(ctx.bodyAsClass(Commande.class), ctx.attribute("userId"));
            ctx.status(201).json(c);
        });

        // Commande depuis un devis accepté
        app.post("/api/commandes/depuis-devis/{devisId}", ctx -> {
            int devisId = Integer.parseInt(ctx.pathParam("devisId"));
            ctx.status(201).json(service.creerDepuisDevis(devisId, ctx.attribute("userId")));
        });

        app.patch("/api/commandes/{id}/etat", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String etat = body.get("etat") == null ? null : body.get("etat").toString();
            ctx.json(service.changeEtat(id, etat, ctx.attribute("userId")));
        });
    }
}