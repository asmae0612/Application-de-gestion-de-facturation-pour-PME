package com.pme.controller;

import com.pme.service.DevisVersionService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.Map;

public class DevisVersionController {

    private final DevisVersionService service;

    public DevisVersionController(DevisVersionService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/devis/{id}/versions", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findByDevis(id));
        });

        app.post("/api/devis/{id}/versions", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            String commentaire = null;
            if (!ctx.body().isBlank()) {
                Map<?, ?> body = ctx.bodyAsClass(Map.class);
                Object c = body.get("commentaire");
                if (c != null) commentaire = c.toString();
            }
            ctx.status(201).json(service.creerSnapshotManuel(id, commentaire, extractUserId(ctx)));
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