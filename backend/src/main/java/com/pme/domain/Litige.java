package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Table(name = "litige")
public class Litige {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "facture_id")
    private Integer factureId;

    @Column(name = "client_id")
    private Integer clientId;

    @Column(name = "motif")
    private String motif;

    @Column(name = "description")
    private String description;

    @Column(name = "statut")
    private String statut;

    @Column(name = "montant_conteste")
    private BigDecimal montantConteste = BigDecimal.ZERO;

    @Column(name = "date_ouverture")
    private LocalDate dateOuverture;

    @Column(name = "date_resolution")
    private LocalDate dateResolution;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Litige() {
    }

    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDate getDateOuverture() { return dateOuverture; }
    public void setDateOuverture(LocalDate dateOuverture) { this.dateOuverture = dateOuverture; }

    public LocalDate getDateResolution() { return dateResolution; }
    public void setDateResolution(LocalDate dateResolution) { this.dateResolution = dateResolution; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getFactureId() { return factureId; }
    public void setFactureId(Integer factureId) { this.factureId = factureId; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public BigDecimal getMontantConteste() { return montantConteste; }
    public void setMontantConteste(BigDecimal montantConteste) { this.montantConteste = montantConteste; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}