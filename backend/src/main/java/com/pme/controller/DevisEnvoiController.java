package com.pme.controller;

import com.pme.service.DevisEnvoiService;
import io.javalin.Javalin;

public class DevisEnvoiController {

    private final DevisEnvoiService service;

    public DevisEnvoiController(DevisEnvoiService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // Envoie le devis par e-mail avec son PDF et le passe à ENVOYE
        app.post("/api/devis/{id}/envoyer", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.envoyer(id, extractUserId(ctx)));
        });

        // PDF du devis (aperçu / téléchargement)
        app.get("/api/devis/{id}/pdf", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            byte[] bytes = service.pdf(id);
            ctx.contentType("application/pdf")
                    .header("Content-Disposition", "inline; filename=devis-" + id + ".pdf")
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