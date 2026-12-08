package com.pme.controller;

import com.pme.service.PaiementService;
import io.javalin.Javalin;

import java.util.Map;

public class PaiementController {

    private final PaiementService service;

    public PaiementController(PaiementService service) {
        this.service = service;
    }

    @SuppressWarnings("unchecked")
    public void register(Javalin app) {
        app.get("/api/paiements", ctx -> ctx.json(service.findAll()));

        app.get("/api/paiements/{id}", ctx ->
                ctx.json(service.findById(Integer.parseInt(ctx.pathParam("id")))));

        app.post("/api/paiements", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);
            ctx.status(201).json(service.enregistrer(body, ctx.attribute("userId")));
        });
    }
}