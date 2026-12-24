package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Commande {

    private Integer id;
    private String numero;
    private Integer clientId;
    private Integer devisId;
    private LocalDate dateCommande;
    private String etat = "EN_ATTENTE";
    private Integer adresseLivraisonId;
    private Integer adresseFacturationId;
    private String conditionsLivraison;
    private String conditionsPaiement;
    private BigDecimal totalHt = BigDecimal.ZERO;
    private BigDecimal totalTva = BigDecimal.ZERO;
    private BigDecimal totalTtc = BigDecimal.ZERO;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<CommandeLigne> lignes = new ArrayList<>();
    private boolean aProduitsLivrables;
    private boolean aServicesRestants;

    public Commande() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public Integer getDevisId() { return devisId; }
    public void setDevisId(Integer devisId) { this.devisId = devisId; }
    public LocalDate getDateCommande() { return dateCommande; }
    public void setDateCommande(LocalDate dateCommande) { this.dateCommande = dateCommande; }
    public String getEtat() { return etat; }
    public void setEtat(String etat) { this.etat = etat; }
    public Integer getAdresseLivraisonId() { return adresseLivraisonId; }
    public void setAdresseLivraisonId(Integer v) { this.adresseLivraisonId = v; }
    public Integer getAdresseFacturationId() { return adresseFacturationId; }
    public void setAdresseFacturationId(Integer v) { this.adresseFacturationId = v; }
    public String getConditionsLivraison() { return conditionsLivraison; }
    public void setConditionsLivraison(String v) { this.conditionsLivraison = v; }
    public String getConditionsPaiement() { return conditionsPaiement; }
    public void setConditionsPaiement(String v) { this.conditionsPaiement = v; }
    public BigDecimal getTotalHt() { return totalHt; }
    public void setTotalHt(BigDecimal totalHt) { this.totalHt = totalHt; }
    public BigDecimal getTotalTva() { return totalTva; }
    public void setTotalTva(BigDecimal totalTva) { this.totalTva = totalTva; }
    public BigDecimal getTotalTtc() { return totalTtc; }
    public void setTotalTtc(BigDecimal totalTtc) { this.totalTtc = totalTtc; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<CommandeLigne> getLignes() { return lignes; }
    public void setLignes(List<CommandeLigne> lignes) { this.lignes = lignes; }
    public boolean getAProduitsLivrables() { return aProduitsLivrables; }
    public void setAProduitsLivrables(boolean aProduitsLivrables) { this.aProduitsLivrables = aProduitsLivrables; }
    public boolean getAServicesRestants() { return aServicesRestants; }
    public void setAServicesRestants(boolean aServicesRestants) { this.aServicesRestants = aServicesRestants; }
}