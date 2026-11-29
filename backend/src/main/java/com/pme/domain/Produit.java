package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.math.BigDecimal;

@Table(name = "produit")
public class Produit {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "code")
    private String code;

    @Column(name = "nom")
    private String nom;

    @Column(name = "description")
    private String description;

    @Column(name = "categorie_id")
    private Integer categorieId;

    @Column(name = "prix_vente")
    private BigDecimal prixVente;

    @Column(name = "taux_tva")
    private BigDecimal tauxTva = new BigDecimal("20");

    @Column(name = "gere_en_stock")
    private Boolean gereEnStock = true;

    @Column(name = "quantite_stock")
    private Integer quantiteStock = 0;

    @Column(name = "seuil_alerte")
    private Integer seuilAlerte = 0;

    @Column(name = "actif")
    private Boolean actif = true;

    public Produit() {
    }

    public Boolean getActif() {
        return actif;
    }

    public void setActif(Boolean actif) {
        this.actif = actif;
    }

    public Integer getCategorieId() {
        return categorieId;
    }

    public void setCategorieId(Integer categorieId) {
        this.categorieId = categorieId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getGereEnStock() {
        return gereEnStock;
    }

    public void setGereEnStock(Boolean gereEnStock) {
        this.gereEnStock = gereEnStock;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public BigDecimal getPrixVente() {
        return prixVente;
    }

    public void setPrixVente(BigDecimal prixVente) {
        this.prixVente = prixVente;
    }

    public Integer getQuantiteStock() {
        return quantiteStock;
    }

    public void setQuantiteStock(Integer quantiteStock) {
        this.quantiteStock = quantiteStock;
    }

    public Integer getSeuilAlerte() {
        return seuilAlerte;
    }

    public void setSeuilAlerte(Integer seuilAlerte) {
        this.seuilAlerte = seuilAlerte;
    }

    public BigDecimal getTauxTva() {
        return tauxTva;
    }

    public void setTauxTva(BigDecimal tauxTva) {
        this.tauxTva = tauxTva;
    }
}