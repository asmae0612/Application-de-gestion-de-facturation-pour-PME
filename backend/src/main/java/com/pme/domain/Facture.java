package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Table(name = "facture")
public class Facture {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "numero")
    private String numero;

    @Column(name = "commande_id")
    private Integer commandeId;

    @Column(name = "client_id")
    private Integer clientId;

    @Column(name = "date_emission")
    private LocalDate dateEmission;

    @Column(name = "date_echeance")
    private LocalDate dateEcheance;

    @Column(name = "statut")
    private String statut = "BROUILLON";

    @Column(name = "total_ht")
    private BigDecimal montantHt = BigDecimal.ZERO;

    @Column(name = "total_tva")
    private BigDecimal montantTva = BigDecimal.ZERO;

    @Column(name = "total_ttc")
    private BigDecimal montantTtc = BigDecimal.ZERO;

    @Column(name = "montant_paye")
    private BigDecimal montantPaye = BigDecimal.ZERO;

    // Non stocké en base : chargé/renvoyé dans le JSON
    private List<FactureLigne> lignes = new ArrayList<>();

    public Facture() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Integer getCommandeId() {
        return commandeId;
    }

    public void setCommandeId(Integer commandeId) {
        this.commandeId = commandeId;
    }

    public Integer getClientId() {
        return clientId;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public void setDateEmission(LocalDate dateEmission) {
        this.dateEmission = dateEmission;
    }

    public LocalDate getDateEcheance() {
        return dateEcheance;
    }

    public void setDateEcheance(LocalDate dateEcheance) {
        this.dateEcheance = dateEcheance;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantHt() {
        return montantHt;
    }

    public void setMontantHt(BigDecimal montantHt) {
        this.montantHt = montantHt;
    }

    public BigDecimal getMontantTva() {
        return montantTva;
    }

    public void setMontantTva(BigDecimal montantTva) {
        this.montantTva = montantTva;
    }

    public BigDecimal getMontantTtc() {
        return montantTtc;
    }

    public void setMontantTtc(BigDecimal montantTtc) {
        this.montantTtc = montantTtc;
    }

    public BigDecimal getMontantPaye() {
        return montantPaye;
    }

    public void setMontantPaye(BigDecimal montantPaye) {
        this.montantPaye = montantPaye;
    }

    public List<FactureLigne> getLignes() {
        return lignes;
    }

    public void setLignes(List<FactureLigne> lignes) {
        this.lignes = lignes;
    }

    // Champ calculé exposé dans le JSON (non persisté)
    public BigDecimal getResteAPayer() {
        BigDecimal ttc = montantTtc != null ? montantTtc : BigDecimal.ZERO;
        BigDecimal paye = montantPaye != null ? montantPaye : BigDecimal.ZERO;
        return ttc.subtract(paye);
    }
}