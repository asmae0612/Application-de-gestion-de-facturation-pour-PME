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
    private LocalDateTime dateMouvement;

    @Column(name = "nature")
    private String nature;

    @Column(name = "quantite")
    private Integer quantite = 0;

    @Column(name = "reference_type")
    private String referenceType;

    @Column(name = "reference_id")
    private Integer referenceId;

    @Column(name = "commentaire")
    private String commentaire;

    public MouvementStock() {
    }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public void setDateMouvement(LocalDateTime dateMouvement) { this.dateMouvement = dateMouvement; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNature() { return nature; }
    public void setNature(String nature) { this.nature = nature; }

    public Integer getProduitId() { return produitId; }
    public void setProduitId(Integer produitId) { this.produitId = produitId; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }

    public Integer getReferenceId() { return referenceId; }
    public void setReferenceId(Integer referenceId) { this.referenceId = referenceId; }

    public String getReferenceType() { return referenceType; }
    public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
}