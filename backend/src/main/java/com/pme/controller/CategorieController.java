package com.pme.controller;

import com.pme.domain.Categorie;
import com.pme.service.CategorieService;
import io.javalin.Javalin;
import io.javalin.http.Context;

public class CategorieController {

    private final CategorieService service;

    public CategorieController(CategorieService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/categories", this::getAll);
        app.get("/api/categories/type/{type}", this::getByType);
        app.get("/api/categories/{id}", this::getById);
        app.post("/api/categories", this::create);
        app.put("/api/categories/{id}", this::update);
        app.delete("/api/categories/{id}", this::delete);
    }

    private void getAll(Context ctx) {
        String type = ctx.queryParam("type");
        boolean activesSeulement = Boolean.parseBoolean(
                ctx.queryParamAsClass("actives", String.class).getOrDefault("false")
        );
        if (type != null && !type.isBlank()) {
            ctx.json(service.findAll(type, activesSeulement ? Boolean.TRUE : null));
        } else {
            ctx.json(service.findAll(activesSeulement));
        }
    }

    private void getByType(Context ctx) {
        String type = ctx.pathParam("type");
        ctx.json(service.findByType(type));
    }

    private void getById(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        ctx.json(service.findById(id));
    }

    private void create(Context ctx) {
        Categorie body = ctx.bodyAsClass(Categorie.class);
        Integer userId = ctx.attribute("userId");
        ctx.status(201).json(service.create(body, userId));
    }

    private void update(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        Categorie body = ctx.bodyAsClass(Categorie.class);
        Integer userId = ctx.attribute("userId");
        ctx.json(service.update(id, body, userId));
    }

    private void delete(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        Integer userId = ctx.attribute("userId");
        service.delete(id, userId);
        ctx.status(204);
    }
}