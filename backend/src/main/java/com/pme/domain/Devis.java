package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Devis {

    private Integer id;
    private String numero;
    private Integer clientId;
    private LocalDate dateEtablissement;
    private LocalDate dateValidite;
    private String etat = "EN_PREPARATION";
    private Integer versionCourante = 1;
    private BigDecimal totalHt = BigDecimal.ZERO;
    private BigDecimal totalTva = BigDecimal.ZERO;
    private BigDecimal totalTtc = BigDecimal.ZERO;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<DevisLigne> lignes = new ArrayList<>();

    public Devis() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public LocalDate getDateEtablissement() { return dateEtablissement; }
    public void setDateEtablissement(LocalDate dateEtablissement) { this.dateEtablissement = dateEtablissement; }
    public LocalDate getDateValidite() { return dateValidite; }
    public void setDateValidite(LocalDate dateValidite) { this.dateValidite = dateValidite; }
    public String getEtat() { return etat; }
    public void setEtat(String etat) { this.etat = etat; }
    public Integer getVersionCourante() { return versionCourante; }
    public void setVersionCourante(Integer versionCourante) { this.versionCourante = versionCourante; }
    public BigDecimal getTotalHt() { return totalHt; }
    public void setTotalHt(BigDecimal totalHt) { this.totalHt = totalHt; }
    public BigDecimal getTotalTva() { return totalTva; }
    public void setTotalTva(BigDecimal totalTva) { this.totalTva = totalTva; }
    public BigDecimal getTotalTtc() { return totalTtc; }
    public void setTotalTtc(BigDecimal totalTtc) { this.totalTtc = totalTtc; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<DevisLigne> getLignes() { return lignes; }
    public void setLignes(List<DevisLigne> lignes) { this.lignes = lignes; }
}