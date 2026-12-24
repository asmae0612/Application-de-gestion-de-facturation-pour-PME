package com.pme.controller;

import com.pme.domain.Depense;
import com.pme.service.DepenseService;
import io.javalin.Javalin;
import io.javalin.http.Context;

public class DepenseController {

    private final DepenseService service;

    public DepenseController(DepenseService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/depenses", ctx -> ctx.json(service.findAll()));
        app.get("/api/depenses/{id}", ctx -> ctx.json(service.findById(id(ctx))));

        app.post("/api/depenses", ctx -> {
            Depense d = service.create(ctx.bodyAsClass(Depense.class), ctx.attribute("userId"));
            ctx.status(201).json(d);
        });

        app.put("/api/depenses/{id}", ctx -> ctx.json(
                service.update(id(ctx), ctx.bodyAsClass(Depense.class), ctx.attribute("userId"))));

        app.delete("/api/depenses/{id}", ctx -> {
            service.delete(id(ctx), ctx.attribute("userId"));
            ctx.status(204);
        });
    }

    private int id(Context ctx) {
        return ctx.pathParamAsClass("id", Integer.class).get();
    }
}
