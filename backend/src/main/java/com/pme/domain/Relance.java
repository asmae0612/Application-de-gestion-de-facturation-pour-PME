package com.pme.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Relance {

    private Integer id;
    private Integer factureId;
    private Integer niveau = 1;
    private LocalDate dateRelance;
    private String canal;
    private String statut;
    private String commentaire;
    private LocalDateTime createdAt;

    public Relance() {
    }

    public String getCanal() { return canal; }
    public void setCanal(String canal) { this.canal = canal; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDate getDateRelance() { return dateRelance; }
    public void setDateRelance(LocalDate dateRelance) { this.dateRelance = dateRelance; }
    public Integer getFactureId() { return factureId; }
    public void setFactureId(Integer factureId) { this.factureId = factureId; }
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getNiveau() { return niveau; }
    public void setNiveau(Integer niveau) { this.niveau = niveau; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}