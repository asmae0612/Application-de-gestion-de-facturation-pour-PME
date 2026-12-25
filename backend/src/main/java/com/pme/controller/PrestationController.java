package com.pme.controller;

import com.pme.exception.AppException;
import com.pme.service.PrestationService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.LocalDate;
import java.util.Map;

public class PrestationController {

    private final PrestationService prestationService;

    public PrestationController(PrestationService prestationService) {
        this.prestationService = prestationService;
    }

    public void register(Javalin app) {
        // Routes déjà enregistrées dans LivraisonController :
        // POST /api/commandes/{id}/prestations
        // GET  /api/commandes/{id}/prestations
    }

    public void listByCommande(Context ctx) {
        int commandeId = parseInt(ctx.pathParam("id"), "id commande invalide");
        ctx.json(prestationService.findByCommande(commandeId));
    }

    public void create(Context ctx) {
        int commandeId = parseInt(ctx.pathParam("id"), "id commande invalide");
        PrestationRequest body = ctx.bodyAsClass(PrestationRequest.class);

        if (body == null || body.commandeLigneId == null) {
            throw new AppException(400, "commandeLigneId obligatoire");
        }

        LocalDate datePrestation = null;
        if (body.datePrestation != null && !body.datePrestation.isBlank()) {
            datePrestation = LocalDate.parse(body.datePrestation.trim());
        }

        Integer userId = ctx.attribute("userId");
        Map<String, Object> res = prestationService.enregistrer(
                commandeId,
                body.commandeLigneId,
                body.quantite,
                datePrestation,
                body.description,
                userId
        );
        ctx.status(201).json(res);
    }

    private int parseInt(String raw, String msg) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new AppException(400, msg);
        }
    }

    public static class PrestationRequest {
        public Integer commandeLigneId;
        public Integer quantite;
        public String datePrestation;
        public String description;
    }
}