package com.pme.controller;

import com.pme.service.UtilisateurService;
import io.javalin.Javalin;

import java.util.Map;

public class UtilisateurController {

    private final UtilisateurService service;

    public UtilisateurController(UtilisateurService service) {
        this.service = service;
    }

    @SuppressWarnings("unchecked")
    public void register(Javalin app) {
        app.get("/api/utilisateurs", ctx -> ctx.json(service.findAll()));

        app.post("/api/utilisateurs", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);
            ctx.status(201).json(service.create(body, ctx.attribute("userId")));
        });

        app.put("/api/utilisateurs/{id}", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.update(id, body, ctx.attribute("userId")));
        });

        // body : {"actif": true} ou {"actif": false}
        app.patch("/api/utilisateurs/{id}/actif", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);
            int id = Integer.parseInt(ctx.pathParam("id"));
            boolean actif = Boolean.parseBoolean(String.valueOf(body.get("actif")));
            ctx.json(service.changerActif(id, actif, ctx.attribute("userId")));
        });
    }
}