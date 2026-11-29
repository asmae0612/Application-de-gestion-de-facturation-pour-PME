package com.pme;

import com.pme.config.Database;
import com.pme.domain.Client;
import com.pme.orm.GenericRepository;
import io.javalin.Javalin;

import java.sql.Connection;

public class Main {
    public static void main(String[] args) {
        Database.migrate();

        GenericRepository<Client, Integer> clientRepo =
                new GenericRepository<>(Client.class, Database.getDataSource());

        Javalin app = Javalin.create().start(7070);

        app.get("/api/health", ctx -> ctx.result("ok"));

        app.get("/api/health/db", ctx -> {
            try (Connection c = Database.getDataSource().getConnection()) {
                ctx.result("base de donnees ok");
            }
        });

        app.get("/api/clients", ctx -> ctx.json(clientRepo.findAll()));

        app.get("/api/clients/{id}", ctx -> {
            Integer id = Integer.valueOf(ctx.pathParam("id"));
            clientRepo.findById(id).ifPresentOrElse(
                    client -> ctx.json(client),
                    () -> ctx.status(404).result("Client introuvable"));
        });

        app.post("/api/clients", ctx -> {
            Client client = ctx.bodyAsClass(Client.class);
            ctx.status(201).json(clientRepo.save(client));
        });

        app.delete("/api/clients/{id}", ctx -> {
            Integer id = Integer.valueOf(ctx.pathParam("id"));
            ctx.status(clientRepo.deleteById(id) ? 204 : 404);
        });
    }
}