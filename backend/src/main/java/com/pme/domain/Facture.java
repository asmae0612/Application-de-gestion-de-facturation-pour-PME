package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Facture {

    private Integer id;
    private String numero;
    private Integer commandeId;
    private Integer clientId;
    private LocalDate dateEmission;
    private LocalDate dateEcheance;
    private String statut = "BROUILLON";
    private BigDecimal montantHt = BigDecimal.ZERO;
    private BigDecimal montantTva = BigDecimal.ZERO;
    private BigDecimal montantTtc = BigDecimal.ZERO;
    private BigDecimal montantPaye = BigDecimal.ZERO;
    private List<FactureLigne> lignes = new ArrayList<>();

    private String type = "FACTURE";
    private Integer factureOrigineId;
    private BigDecimal montantAvoir = BigDecimal.ZERO;
    private BigDecimal montantRembourse = BigDecimal.ZERO;
    private String modeAvoir;

    public Facture() {}

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Integer getFactureOrigineId() { return factureOrigineId; }
    public void setFactureOrigineId(Integer factureOrigineId) { this.factureOrigineId = factureOrigineId; }
    public BigDecimal getMontantAvoir() { return montantAvoir; }
    public void setMontantAvoir(BigDecimal montantAvoir) { this.montantAvoir = montantAvoir; }
    public BigDecimal getMontantRembourse() { return montantRembourse; }
    public void setMontantRembourse(BigDecimal montantRembourse) { this.montantRembourse = montantRembourse; }
    public String getModeAvoir() { return modeAvoir; }
    public void setModeAvoir(String modeAvoir) { this.modeAvoir = modeAvoir; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getCommandeId() { return commandeId; }
    public void setCommandeId(Integer commandeId) { this.commandeId = commandeId; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public LocalDate getDateEmission() { return dateEmission; }
    public void setDateEmission(LocalDate dateEmission) { this.dateEmission = dateEmission; }
    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public BigDecimal getMontantHt() { return montantHt; }
    public void setMontantHt(BigDecimal montantHt) { this.montantHt = montantHt; }
    public BigDecimal getMontantTva() { return montantTva; }
    public void setMontantTva(BigDecimal montantTva) { this.montantTva = montantTva; }
    public BigDecimal getMontantTtc() { return montantTtc; }
    public void setMontantTtc(BigDecimal montantTtc) { this.montantTtc = montantTtc; }
    public BigDecimal getMontantPaye() { return montantPaye; }
    public void setMontantPaye(BigDecimal montantPaye) { this.montantPaye = montantPaye; }
    public List<FactureLigne> getLignes() { return lignes; }
    public void setLignes(List<FactureLigne> lignes) { this.lignes = lignes; }

    public BigDecimal getResteAPayer() {
        if ("AVOIR".equals(type)) return BigDecimal.ZERO;
        BigDecimal ttc = montantTtc != null ? montantTtc : BigDecimal.ZERO;
        BigDecimal paye = montantPaye != null ? montantPaye : BigDecimal.ZERO;
        BigDecimal avoir = montantAvoir != null ? montantAvoir : BigDecimal.ZERO;
        BigDecimal reste = ttc.subtract(paye).subtract(avoir);
        return reste.max(BigDecimal.ZERO);
    }

    public BigDecimal getTropPercu() {
        if ("AVOIR".equals(type)) return BigDecimal.ZERO;
        BigDecimal ttc = montantTtc != null ? montantTtc : BigDecimal.ZERO;
        BigDecimal paye = montantPaye != null ? montantPaye : BigDecimal.ZERO;
        BigDecimal avoir = montantAvoir != null ? montantAvoir : BigDecimal.ZERO;
        BigDecimal solde = paye.add(avoir).subtract(ttc);
        return solde.max(BigDecimal.ZERO);
    }
}