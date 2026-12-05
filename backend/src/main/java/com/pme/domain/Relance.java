package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Table(name = "relance")
public class Relance {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "facture_id")
    private Integer factureId;

    @Column(name = "niveau")
    private Integer niveau = 1;

    @Column(name = "date_relance")
    private LocalDate dateRelance;

    @Column(name = "canal")
    private String canal;

    @Column(name = "statut")
    private String statut;

    @Column(name = "commentaire")
    private String commentaire;

    @Column(name = "created_at")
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