package com.pme.controller;

import com.pme.exception.AppException;
import com.pme.service.RapportService;
import io.javalin.Javalin;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class RapportController {

    private static final Map<String, Set<String>> RAPPORTS_PAR_ROLE = Map.of(
            "ADMIN", Set.of("indicateurs", "chiffre-affaires", "meilleurs-clients", "factures-en-retard"),
            "GESTIONNAIRE_FINANCIER", Set.of("indicateurs", "chiffre-affaires", "meilleurs-clients", "factures-en-retard"),
            "RESPONSABLE_COMMERCIAL", Set.of("indicateurs", "chiffre-affaires", "meilleurs-clients"),
            "AGENT_FACTURATION", Set.of("indicateurs", "factures-en-retard")
    );

    private final RapportService service;

    public RapportController(RapportService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/rapports/{code}", ctx -> {
            String code = ctx.pathParam("code").trim().toLowerCase(Locale.ROOT);
            String role = ctx.attribute("role");

            Set<String> autorises = RAPPORTS_PAR_ROLE.get(role);
            if (autorises == null || !autorises.contains(code)) {
                throw new AppException(403, "Acces refuse");
            }

            ctx.json(service.generer(code));
        });
    }
}