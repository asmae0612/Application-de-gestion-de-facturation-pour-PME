package com.pme.controller;

import com.pme.exception.AppException;
import com.pme.service.AuditService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/audit", this::getAudit);
    }

    private void getAudit(Context ctx) {
        Integer utilisateurId = parseIntOrNull(ctx.queryParam("utilisateurId"), "utilisateurId");
        String entite = ctx.queryParam("entite");
        LocalDateTime du = parseDateTime(ctx.queryParam("du"), "du", true);
        LocalDateTime au = parseDateTime(ctx.queryParam("au"), "au", false);

        boolean sansFiltre = utilisateurId == null
                && (entite == null || entite.isBlank())
                && du == null
                && au == null;

        var logs = sansFiltre
                ? service.findAll()
                : service.findFiltered(utilisateurId, entite, du, au);

        ctx.header("Cache-Control", "no-store, no-cache, must-revalidate");
        ctx.header("Pragma", "no-cache");
        ctx.json(logs);
    }

    private Integer parseIntOrNull(String raw, String paramName) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new AppException(400, "Parametre " + paramName + " invalide : " + raw);
        }
    }

    private LocalDateTime parseDateTime(String raw, String paramName, boolean startOfDay) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.trim();
        try {
            if (s.length() == 10) {
                LocalDate d = LocalDate.parse(s);
                return startOfDay ? d.atStartOfDay() : d.atTime(LocalTime.MAX);
            }
            if (s.endsWith("Z") || s.contains("+")) {
                return OffsetDateTime.parse(s).toLocalDateTime();
            }
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException e) {
            throw new AppException(400, "Parametre " + paramName + " invalide : " + raw);
        }
    }
}