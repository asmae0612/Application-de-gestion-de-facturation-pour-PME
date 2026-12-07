package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Table(name = "litige")
public class Litige {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "numero")
    private String numero;
    @Column(name = "facture_id")
    private Integer factureId;
    @Column(name = "client_id")
    private Integer clientId;
    @Column(name = "motif")
    private String motif;
    @Column(name = "description")
    private String description;
    @Column(name = "statut")
    private String statut = "OUVERT";
    @Column(name = "montant_conteste")
    private BigDecimal montantConteste;
    @Column(name = "date_ouverture")
    private LocalDate dateOuverture;
    @Column(name = "date_resolution")
    private LocalDate dateResolution;
    @Column(name = "decision")
    private String decision;
    @Column(name = "ouvert_par")
    private Integer ouvertPar;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // pas de @Column : non stockés, servent au JSON
    private List<LitigePiece> pieces = new ArrayList<>();
    private List<LitigeHistorique> historique = new ArrayList<>();

    public Litige() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getFactureId() { return factureId; }
    public void setFactureId(Integer factureId) { this.factureId = factureId; }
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