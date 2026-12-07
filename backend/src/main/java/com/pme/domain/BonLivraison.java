package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Table(name = "bon_livraison")
public class BonLivraison {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "numero")
    private String numero;
    @Column(name = "commande_id")
    private Integer commandeId;
    @Column(name = "date_livraison")
    private LocalDate dateLivraison;
    @Column(name = "adresse_livraison")
    private String adresseLivraison;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // pas de @Column : sert seulement au JSON
    private List<BonLivraisonLigne> lignes = new ArrayList<>();

    public BonLivraison() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getCommandeId() { return commandeId; }
    public void setCommandeId(Integer commandeId) { this.commandeId = commandeId; }
    public LocalDate getDateLivraison() { return dateLivraison; }
    public void setDateLivraison(LocalDate dateLivraison) { this.dateLivraison = dateLivraison; }
    public String getAdresseLivraison() { return adresseLivraison; }
    public void setAdresseLivraison(String adresseLivraison) { this.adresseLivraison = adresseLivraison; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<BonLivraisonLigne> getLignes() { return lignes; }
    public void setLignes(List<BonLivraisonLigne> lignes) { this.lignes = lignes; }
}