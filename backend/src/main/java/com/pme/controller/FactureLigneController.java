package com.pme.controller;

import com.pme.domain.FactureLigne;
import com.pme.service.FactureLigneService;
import io.javalin.Javalin;

public class FactureLigneController {

    private final FactureLigneService service;

    public FactureLigneController(FactureLigneService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/factures/{id}/lignes", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findByFacture(id));
        });

        // Body : {"designation":"Câble","quantite":2,"prixUnitaire":50,"remise":0,"tauxTva":20}
        app.post("/api/factures/{id}/lignes", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            FactureLigne body = ctx.bodyAsClass(FactureLigne.class);
            ctx.status(201).json(service.ajouter(id, body, extractUserId(ctx)));
        });

        app.put("/api/factures/{id}/lignes/{ligneId}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            int ligneId = Integer.parseInt(ctx.pathParam("ligneId"));
            FactureLigne body = ctx.bodyAsClass(FactureLigne.class);
            ctx.json(service.modifier(id, ligneId, body, extractUserId(ctx)));
        });

        app.delete("/api/factures/{id}/lignes/{ligneId}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            int ligneId = Integer.parseInt(ctx.pathParam("ligneId"));
            ctx.json(service.supprimer(id, ligneId, extractUserId(ctx)));
        });
    }

    private Integer extractUserId(io.javalin.http.Context ctx) {
        Object attr = ctx.attribute("userId");
        if (attr instanceof Integer i) {
            return i;
        }
        String header = ctx.header("X-User-Id");
        if (header != null && !header.isBlank()) {
            try {
                return Integer.parseInt(header);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}