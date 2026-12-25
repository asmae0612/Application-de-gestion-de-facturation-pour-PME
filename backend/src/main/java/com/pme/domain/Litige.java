package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Litige {

    private Integer id;
    private String numero;
    private Integer factureId;
    private Integer commandeId;
    private Integer clientId;
    private String motif;
    private String description;
    private String statut = "OUVERT";
    private BigDecimal montantConteste;
    private LocalDate dateOuverture;
    private LocalDate dateResolution;
    private String decision;
    private Integer ouvertPar;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<LitigePiece> pieces = new ArrayList<>();
    private List<LitigeHistorique> historique = new ArrayList<>();

    public Litige() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getFactureId() { return factureId; }
    public void setFactureId(Integer factureId) { this.factureId = factureId; }
    public Integer getCommandeId() { return commandeId; }
    public void setCommandeId(Integer commandeId) { this.commandeId = commandeId; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public BigDecimal getMontantConteste() { return montantConteste; }
    public void setMontantConteste(BigDecimal montantConteste) { this.montantConteste = montantConteste; }
    public LocalDate getDateOuverture() { return dateOuverture; }
    public void setDateOuverture(LocalDate dateOuverture) { this.dateOuverture = dateOuverture; }
    public LocalDate getDateResolution() { return dateResolution; }
    public void setDateResolution(LocalDate dateResolution) { this.dateResolution = dateResolution; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public Integer getOuvertPar() { return ouvertPar; }
    public void setOuvertPar(Integer ouvertPar) { this.ouvertPar = ouvertPar; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<LitigePiece> getPieces() { return pieces; }
    public void setPieces(List<LitigePiece> pieces) { this.pieces = pieces; }
    public List<LitigeHistorique> getHistorique() { return historique; }
    public void setHistorique(List<LitigeHistorique> historique) { this.historique = historique; }
}