package com.pme;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pme.config.Database;
import com.pme.controller.AuditController;
import com.pme.controller.AuthController;
import com.pme.controller.ClientController;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.ClientRepository;
import com.pme.repository.UtilisateurRepository;
import com.pme.security.AccessManager;
import com.pme.security.JwtUtil;
import com.pme.service.AuditService;
import com.pme.service.AuthService;
import com.pme.service.ClientService;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

import javax.sql.DataSource;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        Database.migrate();
        DataSource ds = Database.getDataSource();

        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        Javalin app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(mapper, false));
            config.bundledPlugins.enableCors(cors ->
                    cors.addRule(rule -> rule.allowHost("http://localhost:5173")));
        });

        // Erreurs : 400, 401, 403, 404 (AppException) et 500 (base de données)
        app.exception(AppException.class,
                (e, ctx) -> ctx.status(e.status).json(Map.of("error", e.getMessage())));
        app.exception(RepositoryException.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("error", "Erreur interne"));
        });

        // Sécurité : toutes les routes /api/* demandent un token
        JwtUtil jwt = new JwtUtil();
        app.before("/api/*", new AccessManager(jwt)::check);

        // Routes
        app.get("/api/health", ctx -> ctx.json(Map.of("status", "ok")));

        AuthService authService = new AuthService(new UtilisateurRepository(ds), jwt);
        authService.creerAdminSiVide();
        new AuthController(authService).register(app);

        AuditService auditService = new AuditService(ds);
        new AuditController(auditService).register(app);

        new ClientController(new ClientService(new ClientRepository(ds)), auditService).register(app);

        app.start(7070);
    }
}