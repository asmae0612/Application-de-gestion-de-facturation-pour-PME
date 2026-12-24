package com.pme.controller;

import com.pme.domain.Fournisseur;
import com.pme.service.FournisseurService;
import io.javalin.Javalin;
import io.javalin.http.Context;

public class FournisseurController {

    private final FournisseurService service;

    public FournisseurController(FournisseurService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/fournisseurs", ctx -> ctx.json(service.findAll()));
        app.get("/api/fournisseurs/{id}", ctx -> ctx.json(service.findById(id(ctx))));

        app.post("/api/fournisseurs", ctx -> ctx.status(201).json(
                service.create(ctx.bodyAsClass(Fournisseur.class), ctx.attribute("userId"))));

        app.put("/api/fournisseurs/{id}", ctx -> ctx.json(
                service.update(id(ctx), ctx.bodyAsClass(Fournisseur.class), ctx.attribute("userId"))));

        app.delete("/api/fournisseurs/{id}", ctx -> {
            service.deactivate(id(ctx), ctx.attribute("userId"));
            ctx.status(204);
        });
    }

    private int id(Context ctx) {
        return ctx.pathParamAsClass("id", Integer.class).get();
    }
}
