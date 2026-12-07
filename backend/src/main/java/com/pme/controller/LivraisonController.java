package com.pme.controller;

import com.pme.domain.BonLivraison;
import com.pme.domain.Prestation;
import com.pme.service.LivraisonService;
import io.javalin.Javalin;

public class LivraisonController {

    private final LivraisonService service;

    public LivraisonController(LivraisonService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // Livrer des produits d'une commande
        app.post("/api/commandes/{id}/livraisons", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            BonLivraison bl = service.livrer(id, ctx.bodyAsClass(BonLivraison.class), ctx.attribute("userId"));
            ctx.status(201).json(bl);
        });

        // Bons de livraison d'une commande
        app.get("/api/commandes/{id}/livraisons", ctx ->
                ctx.json(service.parCommande(Integer.parseInt(ctx.pathParam("id")))));

        // Un bon de livraison
        app.get("/api/livraisons/{id}", ctx ->
                ctx.json(service.findById(Integer.parseInt(ctx.pathParam("id")))));

        // Prestations de service
        app.post("/api/commandes/{id}/prestations", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Prestation p = service.enregistrerPrestation(id, ctx.bodyAsClass(Prestation.class), ctx.attribute("userId"));
            ctx.status(201).json(p);
        });

        app.get("/api/commandes/{id}/prestations", ctx ->
                ctx.json(service.prestations(Integer.parseInt(ctx.pathParam("id")))));
    }
}