package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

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

    public BonLivraison() {
    }

    public String getAdresseLivraison() {
        return adresseLivraison;
    }

    public void setAdresseLivraison(String adresseLivraison) {
        this.adresseLivraison = adresseLivraison;
    }

    public Integer getCommandeId() {
        return commandeId;
    }

    public void setCommandeId(Integer commandeId) {
        this.commandeId = commandeId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDate getDateLivraison() {
        return dateLivraison;
    }

    public void setDateLivraison(LocalDate dateLivraison) {
        this.dateLivraison = dateLivraison;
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
}