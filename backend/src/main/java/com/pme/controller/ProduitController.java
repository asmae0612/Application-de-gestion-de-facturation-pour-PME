package com.pme.controller;

import com.pme.domain.Produit;
import com.pme.service.ProduitService;
import io.javalin.Javalin;
import io.javalin.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Map;

public class ProduitController {

    private final ProduitService service;

    public ProduitController(ProduitService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/produits", ctx -> ctx.json(service.findAll()));

        app.get("/api/produits/alertes-stock", ctx -> ctx.json(service.getAlertesStockBas()));

        app.get("/api/produits/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findById(id));
        });

        app.post("/api/produits", ctx -> {
            Produit body = ctx.bodyAsClass(Produit.class);
            Integer userId = ctx.attribute("userId");
            Produit created = service.create(body, userId);
            ctx.status(HttpStatus.CREATED).json(created);
        });

        app.put("/api/produits/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Produit body = ctx.bodyAsClass(Produit.class);
            Integer userId = ctx.attribute("userId");
            ctx.json(service.update(id, body, userId));
        });

        app.patch("/api/produits/{id}/deactivate", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Integer userId = ctx.attribute("userId");
            service.deactivate(id, userId);
            ctx.status(HttpStatus.NO_CONTENT);
        });

        app.delete("/api/produits/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Integer userId = ctx.attribute("userId");
            service.delete(id, userId);
            ctx.status(HttpStatus.NO_CONTENT);
        });

        app.get("/api/produits/tarif", ctx -> {
            BigDecimal prixUnitaire = new BigDecimal(ctx.queryParam("prixUnitaire"));
            int quantite = Integer.parseInt(ctx.queryParam("quantite"));
            BigDecimal remisePct = service.calculerRemiseGrille(quantite);
            BigDecimal prixRemise = service.calculerPrixUnitaireAvecRemise(prixUnitaire, quantite);
            ctx.json(Map.of(
                    "quantite", quantite,
                    "remisePourcent", remisePct,
                    "prixUnitaireRemise", prixRemise
            ));
        });
    }
}