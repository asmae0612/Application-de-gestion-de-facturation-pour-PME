package com.pme.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pme.domain.AuditLog;
import com.pme.repository.AuditLogRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

public class AuditService {

    private final AuditLogRepository repo;
    private static final ObjectMapper JSON = new ObjectMapper();

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    public void log(Integer userId, String action, String entite, Object entiteId, String details) {
        log(userId, action, entite, entiteId, details, null);
    }

    public void log(Integer userId, String action, String entite, Object entiteId, String details, String adresseIp) {
        try {
            AuditLog trace = new AuditLog();
            trace.setUtilisateurId(userId);
            trace.setAction(normalizeUpper(action, "ACTION"));
            trace.setEntite(normalizeUpper(entite, "SYSTEME"));
            trace.setEntiteId(entiteId != null ? String.valueOf(entiteId) : null);
            trace.setDetails(toJson(details));
            trace.setAdresseIp(adresseIp);
            trace.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
            repo.save(trace);
        } catch (Exception e) {
            System.err.printf(
                    "[AUDIT ERROR] userId=%s action=%s entite=%s id=%s -> %s%n",
                    userId, action, entite, entiteId, e.getMessage()
            );
            e.printStackTrace();
        }
    }

    public List<AuditLog> findAll() {
        return repo.findAll();
    }

    public List<AuditLog> findFiltered(Integer utilisateurId, String entite,
                                       LocalDateTime du, LocalDateTime au) {
        String normalizedEntite = (entite == null || entite.isBlank())
                ? null
                : normalizeUpper(entite, null);
        return repo.findFiltered(utilisateurId, normalizedEntite, du, au);
    }

    private String normalizeUpper(String value, String fallback) {
        if (value == null) return fallback;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? fallback : trimmed.toUpperCase(Locale.ROOT);
    }

    private String toJson(String texte) {
        try {
            return JSON.writeValueAsString(texte == null ? "" : texte);
        } catch (JsonProcessingException e) {
            return "\"\"";
        }
    }
}