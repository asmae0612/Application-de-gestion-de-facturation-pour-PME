package com.pme.controller;

import com.pme.domain.MouvementStock;
import com.pme.service.StockService;
import io.javalin.Javalin;

public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // /api/stock/mouvements  ou  /api/stock/mouvements?produitId=3
        app.get("/api/stock/mouvements", ctx -> {
            String p = ctx.queryParam("produitId");
            ctx.json(service.historique(p == null ? null : Integer.valueOf(p)));
        });

        app.post("/api/stock/mouvements", ctx -> {
            MouvementStock m = ctx.bodyAsClass(MouvementStock.class);
            Integer userId = ctx.attribute("userId");
            ctx.status(201).json(service.enregistrer(m, userId));
        });
    }
}