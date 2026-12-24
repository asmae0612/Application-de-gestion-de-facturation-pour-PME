package com.pme.controller;

import com.pme.domain.Service;
import com.pme.service.ServiceService;
import io.javalin.Javalin;

public class ServiceController {

    private final ServiceService serviceService;

    public ServiceController(ServiceService serviceService) {
        this.serviceService = serviceService;
    }

    public void register(Javalin app) {
        app.get("/api/services", ctx -> ctx.json(serviceService.findAll()));

        app.get("/api/services/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(serviceService.findById(id));
        });

        app.post("/api/services", ctx -> {
            Service body = ctx.bodyAsClass(Service.class);
            Integer userId = ctx.attribute("userId");
            ctx.status(201).json(serviceService.create(body, userId));
        });

        app.put("/api/services/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Service body = ctx.bodyAsClass(Service.class);
            Integer userId = ctx.attribute("userId");
            ctx.json(serviceService.update(id, body, userId));
        });

        app.patch("/api/services/{id}/deactivate", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Integer userId = ctx.attribute("userId");
            serviceService.deactivate(id, userId);
            ctx.status(204);
        });

        app.delete("/api/services/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Integer userId = ctx.attribute("userId");
            serviceService.delete(id, userId);
            ctx.status(204);
        });
    }
}