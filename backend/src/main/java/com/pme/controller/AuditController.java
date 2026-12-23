package com.pme.controller;

import com.pme.service.AuditService;
import io.javalin.Javalin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class AuditController {

    private final AuditService service;

    public AuditController(AuditService service) {
        this.service = service;
    }

    public void register(Javalin app) {
        app.get("/api/audit", ctx -> {
            Integer utilisateurId = parseIntOrNull(ctx.queryParam("utilisateurId"));
            String entite = ctx.queryParam("entite");
            LocalDateTime du = parseDateTimeStart(ctx.queryParam("du"));
            LocalDateTime au = parseDateTimeEnd(ctx.queryParam("au"));

            if (utilisateurId == null && (entite == null || entite.isBlank()) && du == null && au == null) {
                ctx.json(service.findAll());
            } else {
                ctx.json(service.findFiltered(utilisateurId, entite, du, au));
            }
        });
    }

    private Integer parseIntOrNull(String v) {
        if (v == null || v.isBlank()) return null;
        return Integer.parseInt(v.trim());
    }

    private LocalDateTime parseDateTimeStart(String v) {
        if (v == null || v.isBlank()) return null;
        String s = v.trim();
        return s.length() == 10 ? LocalDate.parse(s).atStartOfDay() : LocalDateTime.parse(s);
    }

    private LocalDateTime parseDateTimeEnd(String v) {
        if (v == null || v.isBlank()) return null;
        String s = v.trim();
        return s.length() == 10 ? LocalDate.parse(s).atTime(LocalTime.MAX) : LocalDateTime.parse(s);
    }
}