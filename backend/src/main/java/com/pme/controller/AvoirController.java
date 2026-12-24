package com.pme.controller;

import com.pme.exception.AppException;
import com.pme.service.AvoirService;
import com.pme.service.FactureService;
import io.javalin.Javalin;

import java.util.HashMap;
import java.util.Map;

public class AvoirController {

    private final AvoirService service;
    private final FactureService factureService;

    public AvoirController(AvoirService service, FactureService factureService) {
        this.service = service;
        this.factureService = factureService;
    }

    public void register(Javalin app) {
        // Corps : {"motif": "...", "lignes": {"ligneId": quantite}} ; sans "lignes" = avoir total
        app.post("/api/factures/{id}/avoir", ctx -> {
            int factureId = ctx.pathParamAsClass("id", Integer.class).get();
            Map<?, ?> body = ctx.bodyAsClass(Map.class);

            Map<Integer, Integer> lignes = new HashMap<>();
            if (body.get("lignes") instanceof Map<?, ?> demandes) {
                try {
                    demandes.forEach((k, v) -> lignes.put(
                            Integer.valueOf(String.valueOf(k)), Integer.valueOf(String.valueOf(v))));
                } catch (NumberFormatException e) {
                    throw new AppException(400, "Lignes invalides");
                }
            }
            Object motif = body.get("motif");
            int avoirId = service.creer(factureId, lignes,
                    motif == null ? null : motif.toString(), ctx.attribute("userId"));
            ctx.status(201).json(factureService.findById(avoirId));
        });
    }
}
