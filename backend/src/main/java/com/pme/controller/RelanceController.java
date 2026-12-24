package com.pme.controller;

import com.pme.service.RelanceService;
import io.javalin.Javalin;

public class RelanceController {

    private final RelanceService service;

    public RelanceController(RelanceService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // Historique des relances envoyées
        app.get("/api/relances", ctx -> ctx.json(service.findAll()));

        // Relancer une facture à la main (niveau suivant)
        app.post("/api/relances/facture/{id}", ctx ->
                ctx.status(201).json(service.relancer(
                        Integer.parseInt(ctx.pathParam("id")), ctx.attribute("userId"))));
    }
}
