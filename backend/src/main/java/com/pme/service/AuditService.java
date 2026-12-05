package com.pme.service;

import com.pme.domain.AuditLog;
import com.pme.repository.AuditLogRepository;
import java.time.LocalDateTime;
import java.util.List;

public class AuditService {

    private final AuditLogRepository repo;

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
            trace.setDetails(details);
            trace.setCreatedAt(LocalDateTime.now());
            repo.save(trace);
        } catch (Exception e) {
            e.printStackTrace(); // l'audit ne doit jamais bloquer le reste
        }
    }

    // Lecture via le mini-ORM (ou tri/limite si tu ajoutes une méthode dans AuditLogRepository)
    public List<AuditLog> findAll() {
        return repo.findAll();
    }
}