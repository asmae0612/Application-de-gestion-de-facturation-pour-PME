package com.pme;

import com.pme.config.Database;
import io.javalin.Javalin;

import java.sql.Connection;

public class Main {
    public static void main(String[] args) {
        Database.migrate();

        Javalin app = Javalin.create().start(7070);

        app.get("/api/health", ctx -> ctx.result("ok"));

        app.get("/api/health/db", ctx -> {
            try (Connection c = Database.getDataSource().getConnection()) {
                ctx.result("base de donnees ok");
            }
        });
    }
}