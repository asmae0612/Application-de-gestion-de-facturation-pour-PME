package com.pme.controller;

import com.pme.domain.Devis;
import com.pme.service.DevisService;
import io.javalin.Javalin;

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
                int clientId = Integer.parseInt(clientParam);
                ctx.json(service.findByClient(clientId));
            } else {
                ctx.json(service.findAll());
            }
        });

        app.get("/api/devis/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findById(id));
        });

        app.post("/api/devis", ctx -> {
            Devis body = ctx.bodyAsClass(Devis.class);
            Integer userId = extractUserId(ctx);
            Devis created = service.create(body, userId);
            ctx.status(201).json(created);
        });

        app.put("/api/devis/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Devis body = ctx.bodyAsClass(Devis.class);
            Integer userId = extractUserId(ctx);
            ctx.json(service.update(id, body, userId));
        });

        app.patch("/api/devis/{id}/etat", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String etat = body.get("etat") != null ? body.get("etat").toString() : null;
            Integer userId = extractUserId(ctx);
            ctx.json(service.changeEtat(id, etat, userId));
        });
        app.get("/api/devis/{id}/versions", ctx ->
                ctx.json(service.versions(Integer.parseInt(ctx.pathParam("id")))));
    }

    private Integer extractUserId(io.javalin.http.Context ctx) {
        Object attr = ctx.attribute("userId");
        if (attr instanceof Integer i) {
            return i;
        }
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