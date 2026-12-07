package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

@Table(name = "devis")
public class Devis {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "numero")
    private String numero;

    @Column(name = "client_id")
    private Integer clientId;

    @Column(name = "date_etablissement")
    private LocalDate dateEtablissement;

    @Column(name = "date_validite")
    private LocalDate dateValidite;

    @Column(name = "etat")
    private String etat = "EN_PREPARATION";

    @Column(name = "version_courante")
    private Integer versionCourante = 1;

    @Column(name = "total_ht")
    private BigDecimal totalHt = BigDecimal.ZERO;

    @Column(name = "total_tva")
    private BigDecimal totalTva = BigDecimal.ZERO;

    @Column(name = "total_ttc")
    private BigDecimal totalTtc = BigDecimal.ZERO;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    private List<DevisLigne> lignes = new ArrayList<>();

    public Devis() {
    }

    public Integer getClientId() {
        return clientId;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDate getDateEtablissement() {
        return dateEtablissement;
    }

    public void setDateEtablissement(LocalDate dateEtablissement) {
        this.dateEtablissement = dateEtablissement;
    }

    public LocalDate getDateValidite() {
        return dateValidite;
    }

    public void setDateValidite(LocalDate dateValidite) {
        this.dateValidite = dateValidite;
    }

    public String getEtat() {
        return etat;
    }

    public void setEtat(String etat) {
        this.etat = etat;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public BigDecimal getTotalHt() {
        return totalHt;
    }

    public void setTotalHt(BigDecimal totalHt) {
        this.totalHt = totalHt;
    }

    public BigDecimal getTotalTtc() {
        return totalTtc;
    }

    public void setTotalTtc(BigDecimal totalTtc) {
        this.totalTtc = totalTtc;
    }

    public BigDecimal getTotalTva() {
        return totalTva;
    }

    public void setTotalTva(BigDecimal totalTva) {
        this.totalTva = totalTva;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getVersionCourante() {
        return versionCourante;
    }

    public void setVersionCourante(Integer versionCourante) {
        this.versionCourante = versionCourante;
    }

    public List<DevisLigne> getLignes() { return lignes; }

    public void setLignes(List<DevisLigne> lignes) { this.lignes = lignes;}
    }