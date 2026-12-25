package com.pme.domain;

import java.time.LocalDateTime;

public class MouvementStock {

    private Integer id;
    private Integer produitId;
    private LocalDateTime dateMouvement = LocalDateTime.now();
    private String nature; // ENTREE, SORTIE, RETOUR, AJUSTEMENT
    private Integer quantite;
    private Boolean commercialisable = true;
    private String referenceType; // COMMANDE, LIVRAISON, RETOUR, INVENTAIRE
    private Integer referenceId;
    private String commentaire;

    public MouvementStock() {
    }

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
    public Boolean getCommercialisable() { return commercialisable; }
    public void setCommercialisable(Boolean commercialisable) { this.commercialisable = commercialisable; }
    public String getReferenceType() { return referenceType; }
    public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
    public Integer getReferenceId() { return referenceId; }
    public void setReferenceId(Integer referenceId) { this.referenceId = referenceId; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}