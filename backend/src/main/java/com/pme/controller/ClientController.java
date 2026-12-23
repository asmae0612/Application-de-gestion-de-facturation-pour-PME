package com.pme.controller;

import com.pme.domain.Client;
import com.pme.service.AuditService;
import com.pme.service.ClientService;
import io.javalin.Javalin;
import io.javalin.http.Context;

public class ClientController {

    private final ClientService service;
    private final AuditService audit;

    public ClientController(ClientService service, AuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    public void register(Javalin app) {
        app.get("/api/clients", ctx -> ctx.json(service.findAll()));
        app.get("/api/clients/{id}", ctx -> ctx.json(service.findById(id(ctx))));
        app.get("/api/clients/{id}/historique", ctx -> ctx.json(service.getHistorique(id(ctx))));

        app.post("/api/clients", ctx -> {
            Client c = service.create(ctx.bodyAsClass(Client.class));
            audit.log(ctx.attribute("userId"), "CREATION", "CLIENT", c.getId(), c.getCode() + " " + c.getNom());
            ctx.status(201).json(c);
        });

        app.put("/api/clients/{id}", ctx -> {
            Client c = service.update(id(ctx), ctx.bodyAsClass(Client.class));
            audit.log(ctx.attribute("userId"), "MODIFICATION", "CLIENT", c.getId(), c.getCode() + " " + c.getNom());
            ctx.json(c);
        });

        app.delete("/api/clients/{id}", ctx -> {
            int clientId = id(ctx);
            service.deactivate(clientId);
            audit.log(ctx.attribute("userId"), "DESACTIVATION", "CLIENT", clientId, "client desactive");
            ctx.status(204);
        });
    }

    private int id(Context ctx) {
        return ctx.pathParamAsClass("id", Integer.class).get();
    }
}