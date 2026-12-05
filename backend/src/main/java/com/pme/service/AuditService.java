package com.pme.service;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.pme.domain.AuditLog;
import com.pme.repository.AuditLogRepository;
import java.time.LocalDateTime;
import java.util.List;

public class AuditService {

    private final AuditLogRepository repo;
    private static final ObjectMapper JSON = new ObjectMapper();

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    // Enregistre une trace : qui, quoi, sur quoi
    public void log(Integer userId, String action, String entite, Object entiteId, String details) {
        try {
            AuditLog trace = new AuditLog();
            trace.setUtilisateurId(userId);
            trace.setAction(action);
            trace.setEntite(entite);
            trace.setEntiteId(entiteId != null ? String.valueOf(entiteId) : null);
            trace.setDetails(toJson(details));
            trace.setCreatedAt(LocalDateTime.now());
            repo.save(trace);
        } catch (Exception e) {
            e.printStackTrace(); // l'audit ne doit jamais bloquer le reste
        }
    }
    // Transforme un texte simple en JSON valide : CLI-005 Test  ->  "CLI-005 Test"
    private String toJson(String texte) {
        try {
            return JSON.writeValueAsString(texte == null ? "" : texte);
        } catch (JsonProcessingException e) {
            return "\"\"";
        }
    }

    // Lecture via le mini-ORM (ou tri/limite si tu ajoutes une méthode dans AuditLogRepository)
    public List<AuditLog> findAll() {
        return repo.findAll();
    }
}