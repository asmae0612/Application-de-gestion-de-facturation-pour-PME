package com.pme.domain;

import java.time.LocalDateTime;

public class AuditLog {

    private Integer id;
    private Integer utilisateurId;
    private String action;
    private String entite;
    private String entiteId;
    private String details;
    private String adresseIp;
    private LocalDateTime createdAt;

    public AuditLog() {
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getAdresseIp() { return adresseIp; }
    public void setAdresseIp(String adresseIp) { this.adresseIp = adresseIp; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getEntite() { return entite; }
    public void setEntite(String entite) { this.entite = entite; }
    public String getEntiteId() { return entiteId; }
    public void setEntiteId(String entiteId) { this.entiteId = entiteId; }
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Integer utilisateurId) { this.utilisateurId = utilisateurId; }
}