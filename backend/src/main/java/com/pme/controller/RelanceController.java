package com.pme.controller;

import com.pme.service.RelanceService;
import io.javalin.Javalin;

public class RelanceController {

    public record RelanceRequest(Integer niveau, String commentaire) {}

    private final RelanceService service;

    public RelanceController(RelanceService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/relances", ctx -> ctx.json(service.findAll()));

        app.post("/api/relances/facture/{id}", ctx -> {
            int factureId = Integer.parseInt(ctx.pathParam("id"));
            Integer userId = ctx.attribute("userId");
            RelanceRequest req = ctx.body().isBlank()
                    ? new RelanceRequest(null, null)
                    : ctx.bodyAsClass(RelanceRequest.class);

            ctx.status(201).json(
                    service.relancer(factureId, userId, req.niveau(), req.commentaire())
            );
        });
    }
}