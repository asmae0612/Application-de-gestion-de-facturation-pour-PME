package com.pme.controller;

import com.pme.domain.Devis;
import com.pme.service.DevisService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.Map;

public class DevisController {

    private final DevisService service;

    public DevisController(DevisService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/devis", ctx -> {
            String clientParam = ctx.queryParam("clientId");
            if (clientParam != null && !clientParam.isBlank()) {
                ctx.json(service.findByClient(Integer.parseInt(clientParam)));
            } else {
                ctx.json(service.findAll());
            }
        });

        app.get("/api/devis/{id}", ctx ->
                ctx.json(service.findById(Integer.parseInt(ctx.pathParam("id")))));

        app.post("/api/devis", ctx ->
                ctx.status(201).json(service.create(ctx.bodyAsClass(Devis.class), extractUserId(ctx))));

        app.put("/api/devis/{id}", ctx ->
                ctx.json(service.update(Integer.parseInt(ctx.pathParam("id")), ctx.bodyAsClass(Devis.class), extractUserId(ctx))));

        app.patch("/api/devis/{id}/etat", ctx -> {
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String etat = body.get("etat") != null ? body.get("etat").toString() : null;
            ctx.json(service.changeEtat(Integer.parseInt(ctx.pathParam("id")), etat, extractUserId(ctx)));
        });
    }

    private Integer extractUserId(Context ctx) {
        Object attr = ctx.attribute("userId");
        if (attr instanceof Integer i) return i;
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