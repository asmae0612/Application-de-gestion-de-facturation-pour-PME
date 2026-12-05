package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Table(name = "prestation")
public class Prestation {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "commande_ligne_id")
    private Integer commandeLigneId;

    @Column(name = "date_prestation")
    private LocalDate datePrestation;

    @Column(name = "quantite")
    private Integer quantite = 1;

    @Column(name = "description")
    private String description;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public Prestation() {
    }

    public Integer getCommandeLigneId() { return commandeLigneId; }
    public void setCommandeLigneId(Integer commandeLigneId) { this.commandeLigneId = commandeLigneId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDate getDatePrestation() { return datePrestation; }
    public void setDatePrestation(LocalDate datePrestation) { this.datePrestation = datePrestation; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }
}