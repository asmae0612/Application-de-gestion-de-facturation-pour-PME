package com.pme.controller;

import com.pme.service.FactureEnvoiService;
import io.javalin.Javalin;

public class FactureEnvoiController {

    private final FactureEnvoiService service;

    public FactureEnvoiController(FactureEnvoiService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // Envoie la facture par e-mail avec son PDF
        app.post("/api/factures/{id}/envoyer", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.envoyer(id, extractUserId(ctx)));
        });

        // PDF de la facture (aperçu / téléchargement)
        app.get("/api/factures/{id}/pdf", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            byte[] bytes = service.pdf(id);
            ctx.contentType("application/pdf")
                    .header("Content-Disposition", "inline; filename=facture-" + id + ".pdf")
                    .result(bytes);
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