package com.pme.controller;

import com.pme.service.AuthService;
import io.javalin.Javalin;

import java.util.Map;

public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.post("/api/auth/login", ctx -> {
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String token = service.login((String) body.get("username"), (String) body.get("password"));
            ctx.json(Map.of("token", token));
        });

        app.get("/api/auth/me", ctx -> {
            Integer userId = ctx.attribute("userId");
            ctx.json(service.findById(userId));
        });
    }
}