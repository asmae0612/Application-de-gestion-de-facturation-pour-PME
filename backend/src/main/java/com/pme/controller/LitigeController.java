package com.pme.controller;

import com.pme.domain.Litige;
import com.pme.domain.LitigePiece;
import com.pme.exception.AppException;
import com.pme.service.LitigeService;
import io.javalin.Javalin;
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
        // "factures-eligibles" AVANT "{id}", sinon Javalin le prendrait pour un id
        app.get("/api/litiges/factures-eligibles", ctx -> ctx.json(service.facturesEligibles()));

        app.get("/api/litiges", ctx -> {
            String statut = ctx.queryParam("statut");
            String clientParam = ctx.queryParam("clientId");
            Integer clientId = (clientParam != null && !clientParam.isBlank()) ? Integer.parseInt(clientParam) : null;
            ctx.json(service.findAll(statut, clientId));
        });

        app.get("/api/litiges/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            ctx.json(service.findById(id));
        });

        // Body : {"factureId": 1, "motif": "Colis abîmés", "description": "2 cartons abîmés", "montantConteste": 2000}
        // (motif et montantConteste sont facultatifs)
        app.post("/api/litiges", ctx -> {
            Litige body = ctx.bodyAsClass(Litige.class);
            ctx.status(201).json(service.ouvrir(body, extractUserId(ctx)));
        });

        // Body : {"statut": "RESOLU", "decision": "PAIEMENT_EXIGE", "commentaire": "..."}
        app.patch("/api/litiges/{id}/statut", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String statut = body.get("statut") != null ? body.get("statut").toString() : null;
            String decision = body.get("decision") != null ? body.get("decision").toString() : null;
            String commentaire = body.get("commentaire") != null ? body.get("commentaire").toString() : null;
            ctx.json(service.changerStatut(id, statut, decision, commentaire, extractUserId(ctx)));
        });

        // Body : {"texte": "Le client a envoyé une photo"}
        app.post("/api/litiges/{id}/commentaires", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            Map<?, ?> body = ctx.bodyAsClass(Map.class);
            String texte = body.get("texte") != null ? body.get("texte").toString() : null;
            ctx.status(201).json(service.commenter(id, texte, extractUserId(ctx)));
        });

        // Postman : Body > form-data, champ "fichier" de type File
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

        // Télécharger une pièce justificative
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