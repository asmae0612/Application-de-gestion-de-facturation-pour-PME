package com.pme.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BonLivraison {

    private Integer id;
    private String numero;
    private Integer commandeId;
    private LocalDate dateLivraison;
    private String adresseLivraison;
    private LocalDateTime createdAt;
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