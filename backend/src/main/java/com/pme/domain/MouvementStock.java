package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.time.LocalDateTime;

@Table(name = "mouvement_stock")
public class MouvementStock {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "produit_id")
    private Integer produitId;

    @Column(name = "date_mouvement")
    private LocalDateTime dateMouvement = LocalDateTime.now();

    @Column(name = "nature")
    private String nature; // ENTREE, SORTIE, RETOUR, AJUSTEMENT

    @Column(name = "quantite")
    private Integer quantite;

    @Column(name = "reference_type")
    private String referenceType; // COMMANDE, LIVRAISON, RETOUR, INVENTAIRE

    @Column(name = "reference_id")
    private Integer referenceId;

    @Column(name = "commentaire")
    private String commentaire;

    public MouvementStock() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getProduitId() { return produitId; }
    public void setProduitId(Integer produitId) { this.produitId = produitId; }
    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public void setDateMouvement(LocalDateTime dateMouvement) { this.dateMouvement = dateMouvement; }
    public String getNature() { return nature; }
    public void setNature(String nature) { this.nature = nature; }
    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }
    public String getReferenceType() { return referenceType; }
    public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
    public Integer getReferenceId() { return referenceId; }
    public void setReferenceId(Integer referenceId) { this.referenceId = referenceId; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}