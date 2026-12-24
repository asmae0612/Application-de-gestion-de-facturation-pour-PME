package com.pme.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Prestation {

    private Integer id;
    private Integer commandeLigneId;
    private LocalDate datePrestation;
    private Integer quantite;
    private String description;
    private LocalDateTime createdAt;

    // Champ calculé (non persisté en base, renvoyé dans le JSON)
    private String statut;

    public Prestation() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getCommandeLigneId() { return commandeLigneId; }
    public void setCommandeLigneId(Integer commandeLigneId) { this.commandeLigneId = commandeLigneId; }

    public LocalDate getDatePrestation() { return datePrestation; }
    public void setDatePrestation(LocalDate datePrestation) { this.datePrestation = datePrestation; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}