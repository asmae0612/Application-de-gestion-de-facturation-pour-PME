package com.pme.controller;

import com.pme.domain.Litige;
import com.pme.domain.LitigePiece;
import com.pme.exception.AppException;
import com.pme.service.LitigeService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.UploadedFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

public class LitigeController {

    private final LitigeService service;

    public LitigeController(LitigeService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        // "factures-eligibles" AVANT "{id}"
        app.get("/api/litiges/factures-eligibles", ctx -> ctx.json(service.facturesEligibles()));

        app.get("/api/litiges", ctx -> {
            String statut = ctx.queryParam("statut");
            String clientParam = ctx.queryParam("clientId");
            Integer clientId = (clientParam != null && !clientParam.isBlank()) ? Integer.parseInt(clientParam) : null;
            ctx.json(service.findAll(statut, clientId));
        });

        app.get("/api/litiges/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Litige litige = service.findById(id)
                    .orElseThrow(() -> new AppException(404, "Litige introuvable : " + id));
            ctx.json(litige);
        });

        app.get("/api/litiges/{id}/historique", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findHistorique(id));
        });

        app.get("/api/litiges/{id}/pieces", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findPieces(id));
        });

        app.post("/api/litiges", ctx -> {
            Litige body = ctx.bodyAsClass(Litige.class);
            if (body == null || body.getFactureId() == null) {
                throw new AppException(400, "factureId obligatoire");
            }
            Litige created = service.ouvrir(
                    body.getFactureId(),
                    body.getMotif(),
                    body.getDescription(),
                    body.getMontantConteste(),
                    extractUserId(ctx)
            );
            ctx.status(201).json(created);
        });

        app.patch("/api/litiges/{id}/statut", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String statut = str(body.get("statut"));
            String decision = str(body.get("decision"));
            String commentaire = str(body.get("commentaire"));
            ctx.json(service.changerStatut(id, statut, decision, commentaire, extractUserId(ctx)));
        });

        app.post("/api/litiges/{id}/commentaires", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String texte = str(body.get("texte"));
            ctx.status(201).json(service.commenter(id, texte, extractUserId(ctx)));
        });

        app.post("/api/litiges/{id}/pieces", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            UploadedFile f = ctx.uploadedFile("fichier");
            if (f == null) throw new AppException(400, "Fichier manquant (champ 'fichier')");

            Path dir = Path.of("uploads", "litiges", String.valueOf(id));
            Files.createDirectories(dir);
            String nomSur = System.currentTimeMillis() + "_" + f.filename().replaceAll("[^A-Za-z0-9._-]", "_");
            Path cible = dir.resolve(nomSur);
            try (InputStream in = f.content()) {
                Files.copy(in, cible, StandardCopyOption.REPLACE_EXISTING);
            }
            ctx.status(201).json(service.ajouterPiece(id, f.filename(), cible.toString(), extractUserId(ctx)));
        });

        app.get("/api/litiges/{id}/pieces/{pieceId}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            int pieceId = Integer.parseInt(ctx.pathParam("pieceId"));
            LitigePiece p = service.findPiece(id, pieceId);
            Path fichier = Path.of(p.getChemin());
            if (!Files.exists(fichier)) throw new AppException(404, "Fichier introuvable sur le serveur");
            ctx.header("Content-Disposition", "attachment; filename=\"" + p.getNomFichier() + "\"");
            ctx.result(Files.newInputStream(fichier));
        });
    }

    private String str(Object v) {
        return v != null ? v.toString() : null;
    }

    private Integer extractUserId(Context ctx) {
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