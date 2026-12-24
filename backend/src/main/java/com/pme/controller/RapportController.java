package com.pme.controller;

import com.pme.rapport.RapportService;
import io.javalin.Javalin;

public class RapportController {

    private final RapportService service;

    public RapportController(RapportService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/rapports/{code}", ctx -> ctx.json(service.generer(ctx.pathParam("code"))));
    }
}
