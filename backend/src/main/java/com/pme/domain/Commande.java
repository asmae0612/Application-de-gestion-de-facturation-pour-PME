package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Table(name = "commande")
public class Commande {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "numero")
    private String numero;
    @Column(name = "client_id")
    private Integer clientId;
    @Column(name = "devis_id")
    private Integer devisId;
    @Column(name = "date_commande")
    private LocalDate dateCommande;
    @Column(name = "etat")
    private String etat = "EN_ATTENTE";
    @Column(name = "adresse_livraison_id")
    private Integer adresseLivraisonId;
    @Column(name = "adresse_facturation_id")
    private Integer adresseFacturationId;
    @Column(name = "conditions_livraison")
    private String conditionsLivraison;
    @Column(name = "conditions_paiement")
    private String conditionsPaiement;
    @Column(name = "total_ht")
    private BigDecimal totalHt = BigDecimal.ZERO;
    @Column(name = "total_tva")
    private BigDecimal totalTva = BigDecimal.ZERO;
    @Column(name = "total_ttc")
    private BigDecimal totalTtc = BigDecimal.ZERO;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // pas de @Column : non stocké, sert au JSON
    private List<CommandeLigne> lignes = new ArrayList<>();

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
}