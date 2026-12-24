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

        app.post("/api/commandes", ctx -> {
            Integer userId = ctx.attribute("userId");
            Commande c = service.create(ctx.bodyAsClass(Commande.class), userId);
            ctx.status(201).json(c);
        });

        app.post("/api/commandes/depuis-devis/{devisId}", ctx -> {
            Integer userId = ctx.attribute("userId");
            int devisId = Integer.parseInt(ctx.pathParam("devisId"));
            ctx.status(201).json(service.creerDepuisDevis(devisId, userId));
        });

        app.patch("/api/commandes/{id}/etat", ctx -> {
            Integer userId = ctx.attribute("userId");
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String etat = body.get("etat") == null ? null : body.get("etat").toString();
            ctx.json(service.changeEtat(id, etat, userId));
        });
    }
}