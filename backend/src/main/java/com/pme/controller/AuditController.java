package com.pme.controller;

import com.pme.service.AuditService;
import io.javalin.Javalin;

public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/audit", ctx -> ctx.json(service.findAll()));
    }
}