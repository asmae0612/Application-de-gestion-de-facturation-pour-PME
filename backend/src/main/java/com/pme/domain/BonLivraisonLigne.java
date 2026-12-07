package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

@Table(name = "bon_livraison_ligne")
public class BonLivraisonLigne {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "bon_livraison_id")
    private Integer bonLivraisonId;
    @Column(name = "commande_ligne_id")
    private Integer commandeLigneId;
    @Column(name = "quantite_livree")
    private Integer quantiteLivree;

    public BonLivraisonLigne() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getBonLivraisonId() { return bonLivraisonId; }
    public void setBonLivraisonId(Integer v) { this.bonLivraisonId = v; }
    public Integer getCommandeLigneId() { return commandeLigneId; }
    public void setCommandeLigneId(Integer v) { this.commandeLigneId = v; }
    public Integer getQuantiteLivree() { return quantiteLivree; }
    public void setQuantiteLivree(Integer v) { this.quantiteLivree = v; }
}