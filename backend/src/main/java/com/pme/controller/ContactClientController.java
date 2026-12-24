package com.pme.controller;

import com.pme.domain.ContactClient;
import com.pme.service.ContactClientService;
import io.javalin.Javalin;
import io.javalin.http.Context;

public class ContactClientController {

    private final ContactClientService service;

    public ContactClientController(ContactClientService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/clients/{clientId}/contacts", ctx ->
                ctx.json(service.findByClientId(clientId(ctx))));

        app.get("/api/clients/{clientId}/contacts/{id}", ctx ->
                ctx.json(service.findById(clientId(ctx), id(ctx))));

        app.post("/api/clients/{clientId}/contacts", ctx -> {
            ContactClient saved = service.create(
                    clientId(ctx), ctx.bodyAsClass(ContactClient.class), ctx.attribute("userId"));
            ctx.status(201).json(saved);
        });

        app.put("/api/clients/{clientId}/contacts/{id}", ctx -> {
            ContactClient updated = service.update(
                    clientId(ctx), id(ctx), ctx.bodyAsClass(ContactClient.class), ctx.attribute("userId"));
            ctx.json(updated);
        });

        app.delete("/api/clients/{clientId}/contacts/{id}", ctx -> {
            service.delete(clientId(ctx), id(ctx), ctx.attribute("userId"));
            ctx.status(204);
        });
    }

    private int clientId(Context ctx) {
        return ctx.pathParamAsClass("clientId", Integer.class).get();
    }

    private int id(Context ctx) {
        return ctx.pathParamAsClass("id", Integer.class).get();
    }
}