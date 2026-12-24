package com.pme.controller;

import com.pme.domain.AdresseClient;
import com.pme.service.AdresseClientService;
import io.javalin.Javalin;

public class AdresseClientController {

    private final AdresseClientService service;

    public AdresseClientController(AdresseClientService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/clients/{clientId}/adresses", ctx -> {
            int clientId = ctx.pathParamAsClass("clientId", Integer.class).get();
            ctx.json(service.findByClientId(clientId));
        });

        app.post("/api/clients/{clientId}/adresses", ctx -> {
            int clientId = ctx.pathParamAsClass("clientId", Integer.class).get();
            AdresseClient saved = service.create(
                    clientId,
                    ctx.bodyAsClass(AdresseClient.class),
                    ctx.attribute("userId")
            );
            ctx.status(201).json(saved);
        });

        app.delete("/api/clients/{clientId}/adresses/{id}", ctx -> {
            int clientId = ctx.pathParamAsClass("clientId", Integer.class).get();
            int id = ctx.pathParamAsClass("id", Integer.class).get();
            service.delete(clientId, id, ctx.attribute("userId"));
            ctx.status(204);
        });
    }
}