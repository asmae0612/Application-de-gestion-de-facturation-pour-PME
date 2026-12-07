package com.pme.controller;

import com.pme.domain.Service;
import com.pme.service.ServiceService;
import io.javalin.Javalin;
import io.javalin.http.Context;

public class ServiceController {

    private final ServiceService service;

    public ServiceController(ServiceService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/services", this::getAll);
        app.get("/api/services/{id}", this::getById);
        app.get("/api/services/categorie/{categorieId}", this::getByCategorie);
        app.post("/api/services", this::create);
        app.put("/api/services/{id}", this::update);
        app.delete("/api/services/{id}", this::delete);
    }

    private void getAll(Context ctx) {
        boolean actifsSeulement = Boolean.parseBoolean(
                ctx.queryParamAsClass("actives", String.class).getOrDefault("false")
        );
        ctx.json(service.findAll(actifsSeulement));
    }

    private void getById(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        ctx.json(service.findById(id));
    }

    private void getByCategorie(Context ctx) {
        int categorieId = Integer.parseInt(ctx.pathParam("categorieId"));
        ctx.json(service.findByCategorie(categorieId));
    }

    private void create(Context ctx) {
        Service body = ctx.bodyAsClass(Service.class);
        Integer userId = ctx.attribute("userId");
        ctx.status(201).json(service.create(body, userId));
    }

    private void update(Context ctx) {
        int id = Integer.parseInt(ctx.pathParam("id"));
        Service body = ctx.bodyAsClass(Service.class);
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